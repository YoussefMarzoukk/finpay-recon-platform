package org.fintech.finpay.ledger;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.fintech.finpay.events.AuditEvent;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.MoneyDto;
import org.fintech.finpay.events.PaymentCompletedEvent;
import org.fintech.finpay.events.PaymentFailedEvent;
import org.fintech.finpay.ledger.domain.LedgerDirection;
import org.fintech.finpay.ledger.domain.LedgerEntryEntity;
import org.fintech.finpay.ledger.domain.LedgerEntryType;
import org.fintech.finpay.ledger.repo.LedgerEntryRepository;
import org.fintech.finpay.ledger.service.AuditService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private AuditService auditService;

    private LedgerService ledgerService;

    @BeforeEach
    void setUp() {
        ledgerService = new LedgerService(
                ledgerEntryRepository,
                auditService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new SimpleMeterRegistry()
        );
    }

    @Test
    void paymentCompletedCreatesDebitAndCreditEntries() {
        UUID sourceAccountId = UUID.randomUUID();
        UUID destinationAccountId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        EventEnvelope<PaymentCompletedEvent> event = paymentCompletedEvent(
                paymentId,
                sourceAccountId,
                destinationAccountId
        );

        ledgerService.recordPaymentCompleted(event);

        ArgumentCaptor<LedgerEntryEntity> entryCaptor = ArgumentCaptor.forClass(LedgerEntryEntity.class);
        verify(ledgerEntryRepository, times(2)).save(entryCaptor.capture());

        assertThat(entryCaptor.getAllValues())
                .extracting(LedgerEntryEntity::getDirection)
                .containsExactly(LedgerDirection.DEBIT, LedgerDirection.CREDIT);
        assertThat(entryCaptor.getAllValues())
                .extracting(LedgerEntryEntity::getAccountId)
                .containsExactly(sourceAccountId, destinationAccountId);
        assertThat(entryCaptor.getAllValues())
                .allSatisfy(entry -> {
                    assertThat(entry.getTransactionId()).isEqualTo(paymentId);
                    assertThat(entry.getTransactionType()).isEqualTo(LedgerEntryType.PAYMENT);
                    assertThat(entry.getAmount()).isEqualByComparingTo("25.00");
                    assertThat(entry.getCurrency()).isEqualTo("EUR");
                    assertThat(entry.getEventId()).isEqualTo(event.eventId());
                    assertThat(entry.getCorrelationId()).isEqualTo(event.correlationId());
                });
        verify(auditService).audit(event, "PAYMENT", paymentId);
    }

    @Test
    void paymentFailedCreatesAuditOnly() {
        EventEnvelope<PaymentFailedEvent> event = paymentFailedEvent();

        ledgerService.recordPaymentFailed(event);

        verify(ledgerEntryRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditService).audit(event, "PAYMENT", event.payload().paymentId());
    }

    @Test
    void accountDepositAuditCreatesCreditEntryAndAuditRecord() {
        UUID accountId = UUID.randomUUID();
        EventEnvelope<AuditEvent> event = new EventEnvelope<>(
                UUID.randomUUID(),
                "audit.event.v1",
                1,
                NOW,
                UUID.randomUUID(),
                null,
                "core-api-service",
                new AuditEvent(
                        accountId,
                        "ACCOUNT",
                        "account.deposited.v1",
                        "Initial funding",
                        accountId,
                        new MoneyDto(new BigDecimal("75.00"), "EUR"),
                        NOW
                )
        );

        ledgerService.recordAuditEvent(event);

        ArgumentCaptor<LedgerEntryEntity> entryCaptor = ArgumentCaptor.forClass(LedgerEntryEntity.class);
        verify(ledgerEntryRepository).save(entryCaptor.capture());

        LedgerEntryEntity entry = entryCaptor.getValue();
        assertThat(entry.getAccountId()).isEqualTo(accountId);
        assertThat(entry.getTransactionId()).isEqualTo(accountId);
        assertThat(entry.getTransactionType()).isEqualTo(LedgerEntryType.DEPOSIT);
        assertThat(entry.getDirection()).isEqualTo(LedgerDirection.CREDIT);
        assertThat(entry.getAmount()).isEqualByComparingTo("75.00");
        assertThat(entry.getEventId()).isEqualTo(event.eventId());
        verify(auditService).audit(event, "ACCOUNT", accountId);
    }

    private EventEnvelope<PaymentCompletedEvent> paymentCompletedEvent(
            UUID paymentId,
            UUID sourceAccountId,
            UUID destinationAccountId
    ) {
        return new EventEnvelope<>(
                UUID.randomUUID(),
                "payment.completed.v1",
                1,
                NOW,
                UUID.randomUUID(),
                null,
                "core-api-service",
                new PaymentCompletedEvent(
                        paymentId,
                        sourceAccountId,
                        destinationAccountId,
                        UUID.randomUUID(),
                        new MoneyDto(new BigDecimal("25.00"), "EUR"),
                        "COMPLETED",
                        NOW
                )
        );
    }

    private EventEnvelope<PaymentFailedEvent> paymentFailedEvent() {
        return new EventEnvelope<>(
                UUID.randomUUID(),
                "payment.failed.v1",
                1,
                NOW,
                UUID.randomUUID(),
                null,
                "core-api-service",
                new PaymentFailedEvent(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new MoneyDto(new BigDecimal("25.00"), "EUR"),
                        "FAILED",
                        "INSUFFICIENT_FUNDS",
                        "Source account has insufficient available balance",
                        NOW
                )
        );
    }
}
