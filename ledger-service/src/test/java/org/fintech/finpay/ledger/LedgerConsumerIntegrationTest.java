package org.fintech.finpay.ledger;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.MoneyDto;
import org.fintech.finpay.events.PaymentCompletedEvent;
import org.fintech.finpay.ledger.consumer.PaymentEventConsumer;
import org.fintech.finpay.ledger.repo.AuditEventRepository;
import org.fintech.finpay.ledger.repo.LedgerEntryRepository;
import org.fintech.finpay.ledger.repo.ProcessedEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class LedgerConsumerIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private PaymentEventConsumer paymentEventConsumer;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void paymentCompletedEventCreatesLedgerEntriesOnce() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        String message = objectMapper.copy().findAndRegisterModules().writeValueAsString(new EventEnvelope<>(
                eventId,
                "payment.completed.v1",
                1,
                Instant.parse("2026-06-06T10:00:00Z"),
                UUID.randomUUID(),
                null,
                "core-api-service",
                new PaymentCompletedEvent(
                        paymentId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new MoneyDto(new BigDecimal("25.00"), "EUR"),
                        "COMPLETED",
                        Instant.parse("2026-06-06T10:00:00Z")
                )
        ));

        paymentEventConsumer.onPaymentCompleted(message);
        paymentEventConsumer.onPaymentCompleted(message);

        assertThat(ledgerEntryRepository.countByEventId(eventId)).isEqualTo(2);
        assertThat(auditEventRepository.countByEventId(eventId)).isEqualTo(1);
        assertThat(processedEventRepository.existsById(eventId)).isTrue();
    }
}
