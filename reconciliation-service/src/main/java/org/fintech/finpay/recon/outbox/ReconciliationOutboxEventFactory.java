package org.fintech.finpay.recon.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.MoneyDto;
import org.fintech.finpay.events.ReconciliationMismatchEvent;
import org.fintech.finpay.recon.reconciliation.ReconciliationMismatchEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
public class ReconciliationOutboxEventFactory {

    public static final String RECONCILIATION_MISMATCH = "reconciliation.mismatch.v1";

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ReconciliationOutboxEventFactory(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
        this.clock = clock;
    }

    public OutboxEventEntity mismatch(ReconciliationMismatchEntity mismatch) {
        Instant now = Instant.now(clock);
        ReconciliationMismatchEvent payload = new ReconciliationMismatchEvent(
                mismatch.getId(),
                mismatch.getReconciliationRun().getId(),
                mismatch.getMismatchType().name(),
                mismatch.getInternalTransactionId(),
                mismatch.getExternalReference(),
                money(mismatch.getInternalAmount(), mismatch.getCurrency()),
                money(mismatch.getExternalAmount(), mismatch.getCurrency()),
                mismatch.getDetails(),
                mismatch.getCreatedAt()
        );
        EventEnvelope<ReconciliationMismatchEvent> envelope = new EventEnvelope<>(
                UUID.randomUUID(),
                RECONCILIATION_MISMATCH,
                1,
                now,
                UUID.randomUUID(),
                null,
                "reconciliation-service",
                payload
        );

        return new OutboxEventEntity(
                envelope.eventId(),
                "RECONCILIATION_MISMATCH",
                mismatch.getId(),
                RECONCILIATION_MISMATCH,
                1,
                mismatch.getId().toString(),
                objectMapper.valueToTree(envelope),
                now
        );
    }

    private MoneyDto money(BigDecimal amount, String currency) {
        return amount == null ? null : new MoneyDto(amount, currency);
    }
}
