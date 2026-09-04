package org.fintech.finpay.ledger;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.fintech.finpay.ledger.repo.ProcessedEventRepository;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsumerIdempotencyServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private ConsumerIdempotencyService consumerIdempotencyService;

    @BeforeEach
    void setUp() {
        consumerIdempotencyService = new ConsumerIdempotencyService(
                processedEventRepository,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new SimpleMeterRegistry()
        );
    }

    @Test
    void newEventExecutesOperation() {
        UUID eventId = UUID.randomUUID();
        AtomicBoolean executed = new AtomicBoolean(false);

        when(processedEventRepository.insertIfAbsent(eventId, "ledger-service", "payment.completed.v1", NOW))
                .thenReturn(1);

        boolean processed = consumerIdempotencyService.executeOnce(
                eventId,
                "payment.completed.v1",
                () -> executed.set(true)
        );

        assertThat(processed).isTrue();
        assertThat(executed).isTrue();
    }

    @Test
    void duplicateEventSkipsOperation() {
        UUID eventId = UUID.randomUUID();
        AtomicBoolean executed = new AtomicBoolean(false);

        when(processedEventRepository.insertIfAbsent(eventId, "ledger-service", "payment.completed.v1", NOW))
                .thenReturn(0);

        boolean processed = consumerIdempotencyService.executeOnce(
                eventId,
                "payment.completed.v1",
                () -> executed.set(true)
        );

        assertThat(processed).isFalse();
        assertThat(executed).isFalse();
    }
}
