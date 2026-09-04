package org.fintech.finpay.recon.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "app.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final int batchSize;
    private final Counter successCounter;
    private final Counter failureCounter;

    public OutboxPublisher(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            Clock clock,
            MeterRegistry meterRegistry,
            @Value("${app.outbox.batch-size}") int batchSize
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
        this.clock = clock;
        this.batchSize = batchSize;
        this.successCounter = Counter.builder("outbox.publish.success.total").register(meterRegistry);
        this.failureCounter = Counter.builder("outbox.publish.failure.total").register(meterRegistry);
        Gauge.builder(
                        "outbox.pending.count",
                        outboxEventRepository,
                        repository -> repository.countByStatusIn(List.of(OutboxStatus.NEW, OutboxStatus.FAILED))
                )
                .register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay-ms}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEventEntity> events = outboxEventRepository.findPublishable(Instant.now(clock), batchSize);
        for (OutboxEventEntity event : events) {
            publish(event);
        }
    }

    private void publish(OutboxEventEntity event) {
        Instant now = Instant.now(clock);
        try {
            kafkaTemplate
                    .send(event.getEventType(), event.getPartitionKey(), serializePayload(event))
                    .get(10, TimeUnit.SECONDS);
            event.markPublished(now);
            successCounter.increment();
        } catch (Exception exception) {
            event.markFailed(exception.getMessage(), now);
            failureCounter.increment();
        }
    }

    private String serializePayload(OutboxEventEntity event) throws JsonProcessingException {
        return objectMapper.writeValueAsString(event.getPayload());
    }
}
