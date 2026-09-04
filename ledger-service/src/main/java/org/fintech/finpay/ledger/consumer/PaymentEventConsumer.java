package org.fintech.finpay.ledger.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.PaymentCompletedEvent;
import org.fintech.finpay.events.PaymentCreatedEvent;
import org.fintech.finpay.events.PaymentFailedEvent;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventConsumer {

    private final ConsumerIdempotencyService consumerIdempotencyService;
    private final LedgerService ledgerService;
    private final ObjectMapper objectMapper;

    public PaymentEventConsumer(
            ConsumerIdempotencyService consumerIdempotencyService,
            LedgerService ledgerService,
            ObjectMapper objectMapper
    ) {
        this.consumerIdempotencyService = consumerIdempotencyService;
        this.ledgerService = ledgerService;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
    }

    @KafkaListener(topics = "payment.created.v1", groupId = "ledger-service")
    public void onPaymentCreated(String message) {
        EventEnvelope<PaymentCreatedEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordPaymentCreated(event)
        );
    }

    @KafkaListener(topics = "payment.completed.v1", groupId = "ledger-service")
    public void onPaymentCompleted(String message) {
        EventEnvelope<PaymentCompletedEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordPaymentCompleted(event)
        );
    }

    @KafkaListener(topics = "payment.failed.v1", groupId = "ledger-service")
    public void onPaymentFailed(String message) {
        EventEnvelope<PaymentFailedEvent> event = read(message, new TypeReference<>() {
        });
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordPaymentFailed(event)
        );
    }

    private <T> EventEnvelope<T> read(String message, TypeReference<EventEnvelope<T>> typeReference) {
        try {
            return objectMapper.readValue(message, typeReference);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Payment event payload is malformed", exception);
        }
    }
}
