package org.fintech.finpay.ledger.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.AuditEvent;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditEventConsumer {

    private final ConsumerIdempotencyService consumerIdempotencyService;
    private final LedgerService ledgerService;
    private final ObjectMapper objectMapper;

    public AuditEventConsumer(
            ConsumerIdempotencyService consumerIdempotencyService,
            LedgerService ledgerService,
            ObjectMapper objectMapper
    ) {
        this.consumerIdempotencyService = consumerIdempotencyService;
        this.ledgerService = ledgerService;
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
    }

    @KafkaListener(topics = "audit.event.v1", groupId = "ledger-service")
    public void onAuditEvent(String message) {
        EventEnvelope<AuditEvent> event = read(message);
        consumerIdempotencyService.executeOnce(
                event.eventId(),
                event.eventType(),
                () -> ledgerService.recordAuditEvent(event)
        );
    }

    private EventEnvelope<AuditEvent> read(String message) {
        try {
            return objectMapper.readValue(message, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Audit event payload is malformed", exception);
        }
    }
}
