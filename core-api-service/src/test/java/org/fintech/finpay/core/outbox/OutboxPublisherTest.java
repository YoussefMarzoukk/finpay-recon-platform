package org.fintech.finpay.core.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.fintech.finpay.events.EventEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private OutboxPublisher outboxPublisher;

    @BeforeEach
    void setUp() {
        outboxPublisher = new OutboxPublisher(
                outboxEventRepository,
                kafkaTemplate,
                new ObjectMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC),
                new SimpleMeterRegistry(),
                50
        );
    }

    @Test
    void successfulPublishMarksEventPublished() {
        OutboxEventEntity event = event("payment.completed.v1");

        when(outboxEventRepository.findPublishable(NOW, 50)).thenReturn(List.of(event));
        when(kafkaTemplate.send(eq("payment.completed.v1"), eq(event.getPartitionKey()), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        outboxPublisher.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isEqualTo(NOW);
        assertThat(event.getLastError()).isNull();
    }

    @Test
    void failedPublishMarksEventFailedAndSchedulesRetry() {
        OutboxEventEntity event = event("payment.completed.v1");

        when(outboxEventRepository.findPublishable(NOW, 50)).thenReturn(List.of(event));
        when(kafkaTemplate.send(eq("payment.completed.v1"), eq(event.getPartitionKey()), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));

        outboxPublisher.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getNextAttemptAt()).isAfter(NOW);
        assertThat(event.getLastError()).contains("broker unavailable");
    }

    private OutboxEventEntity event(String eventType) {
        UUID eventId = UUID.randomUUID();
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        EventEnvelope<Map<String, String>> envelope = new EventEnvelope<>(
                eventId,
                eventType,
                1,
                NOW,
                UUID.randomUUID(),
                null,
                "core-api-service",
                Map.of("status", "COMPLETED")
        );

        return new OutboxEventEntity(
                eventId,
                "PAYMENT",
                UUID.randomUUID(),
                eventType,
                1,
                UUID.randomUUID().toString(),
                objectMapper.valueToTree(envelope),
                NOW
        );
    }
}
