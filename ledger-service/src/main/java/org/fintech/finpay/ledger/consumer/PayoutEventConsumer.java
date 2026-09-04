package org.fintech.finpay.ledger.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.PayoutCompletedEvent;
import org.fintech.finpay.events.PayoutFailedEvent;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PayoutEventConsumer {

    private final ConsumerIdempotencyService consumerIdempotencyService;
    private final LedgerService ledgerService;
    private final ObjectMapper objectMapper;

    public PayoutEventConsumer(
            ConsumerIdempotencyService consumerIdempotencyService,
            LedgerService ledgerService,
            ObjectMapper objectMapper
    ) {
        this.consumerIdempotencyService = consumerIdempotencyService;
        this.ledgerService = ledgerService;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
    }

    @KafkaListener(topics = "payout.completed.v1", groupId = "ledger-service")
    public void onPayoutCompleted(String message) {
        EventEnvelope<PayoutCompletedEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordPayoutCompleted(event)
        );
    }

    @KafkaListener(topics = "payout.failed.v1", groupId = "ledger-service")
    public void onPayoutFailed(String message) {
        EventEnvelope<PayoutFailedEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordPayoutFailed(event)
        );
    }

    private <T> EventEnvelope<T> read(String message, TypeReference<EventEnvelope<T>> typeReference) {
        try {
            return objectMapper.readValue(message, typeReference);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Payout event payload is malformed", exception);
        }
    }
}
