package org.fintech.finpay.ledger.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.ReconciliationMismatchEvent;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationEventConsumer {

    private final ConsumerIdempotencyService consumerIdempotencyService;
    private final LedgerService ledgerService;
    private final ObjectMapper objectMapper;

    public ReconciliationEventConsumer(
            ConsumerIdempotencyService consumerIdempotencyService,
            LedgerService ledgerService,
            ObjectMapper objectMapper
    ) {
        this.consumerIdempotencyService = consumerIdempotencyService;
        this.ledgerService = ledgerService;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
    }

    @KafkaListener(topics = "reconciliation.mismatch.v1", groupId = "ledger-service")
    public void onReconciliationMismatch(String message) {
        EventEnvelope<ReconciliationMismatchEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordReconciliationMismatch(event)
        );
    }

    private <T> EventEnvelope<T> read(String message, TypeReference<EventEnvelope<T>> typeReference) {
        try {
            return objectMapper.readValue(message, typeReference);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Reconciliation event payload is malformed", exception);
        }
    }
}
