package org.fintech.finpay.ledger.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.fintech.finpay.ledger.repo.ProcessedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class ConsumerIdempotencyService {

    private static final String CONSUMER_NAME = "ledger-service";

    private final ProcessedEventRepository processedEventRepository;
    private final Clock clock;
    private final Counter consumedCounter;
    private final Counter duplicateCounter;

    public ConsumerIdempotencyService(
            ProcessedEventRepository processedEventRepository,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.processedEventRepository = processedEventRepository;
        this.clock = clock;
        this.consumedCounter = Counter.builder("ledger.events.consumed.total").register(meterRegistry);
        this.duplicateCounter = Counter.builder("ledger.events.duplicates.total").register(meterRegistry);
    }

    @Transactional
    public boolean executeOnce(UUID eventId, String eventType, Runnable operation) {
        int inserted = processedEventRepository.insertIfAbsent(
                eventId,
                CONSUMER_NAME,
                eventType,
                Instant.now(clock)
        );

        if (inserted == 0) {
            duplicateCounter.increment();
            return false;
        }

        operation.run();
        consumedCounter.increment();
        return true;
    }
}
