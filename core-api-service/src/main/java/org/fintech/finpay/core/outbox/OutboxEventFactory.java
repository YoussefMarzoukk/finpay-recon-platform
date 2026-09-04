package org.fintech.finpay.core.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.events.AuditEvent;
import org.fintech.finpay.events.EventEnvelope;
import org.fintech.finpay.events.MoneyDto;
import org.fintech.finpay.events.PaymentCompletedEvent;
import org.fintech.finpay.events.PaymentCreatedEvent;
import org.fintech.finpay.events.PaymentFailedEvent;
import org.fintech.finpay.events.PayoutCompletedEvent;
import org.fintech.finpay.events.PayoutFailedEvent;
import org.fintech.finpay.events.PayoutRequestedEvent;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
public class OutboxEventFactory {

    public static final String AUDIT_EVENT = "audit.event.v1";
    public static final String ACCOUNT_DEPOSITED = "account.deposited.v1";
    public static final String PAYMENT_CREATED = "payment.created.v1";
    public static final String PAYMENT_COMPLETED = "payment.completed.v1";
    public static final String PAYMENT_FAILED = "payment.failed.v1";
    public static final String PAYOUT_REQUESTED = "payout.requested.v1";
    public static final String PAYOUT_COMPLETED = "payout.completed.v1";
    public static final String PAYOUT_FAILED = "payout.failed.v1";

    private static final String PRODUCER = "core-api-service";

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public OutboxEventFactory(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper.copy().findAndRegisterModules();
        this.clock = clock;
    }

    public OutboxEventEntity accountDeposited(
            UUID accountId,
            UUID userId,
            MoneyDto amount,
            String description,
            UUID correlationId,
            Instant occurredAt
    ) {
        AuditEvent payload = new AuditEvent(
                accountId,
                "ACCOUNT",
                ACCOUNT_DEPOSITED,
                description == null || description.isBlank() ? "Account deposit recorded" : description.trim(),
                accountId,
                amount,
                occurredAt
        );
        return event("ACCOUNT", accountId, AUDIT_EVENT, accountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity paymentCreated(
            UUID paymentId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            UUID userId,
            MoneyDto amount,
            UUID correlationId
    ) {
        PaymentCreatedEvent payload = new PaymentCreatedEvent(
                paymentId,
                sourceAccountId,
                destinationAccountId,
                userId,
                amount,
                "CREATED"
        );
        return event("PAYMENT", paymentId, PAYMENT_CREATED, sourceAccountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity paymentCompleted(
            UUID paymentId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            UUID userId,
            MoneyDto amount,
            UUID correlationId,
            Instant completedAt
    ) {
        PaymentCompletedEvent payload = new PaymentCompletedEvent(
                paymentId,
                sourceAccountId,
                destinationAccountId,
                userId,
                amount,
                "COMPLETED",
                completedAt
        );
        return event("PAYMENT", paymentId, PAYMENT_COMPLETED, sourceAccountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity paymentFailed(
            UUID paymentId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            UUID userId,
            MoneyDto amount,
            String failureCode,
            String failureReason,
            UUID correlationId,
            Instant failedAt
    ) {
        PaymentFailedEvent payload = new PaymentFailedEvent(
                paymentId,
                sourceAccountId,
                destinationAccountId,
                userId,
                amount,
                "FAILED",
                failureCode,
                failureReason,
                failedAt
        );
        return event("PAYMENT", paymentId, PAYMENT_FAILED, sourceAccountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity payoutRequested(
            UUID payoutId,
            UUID sourceAccountId,
            UUID userId,
            MoneyDto amount,
            String externalBankAccountMasked,
            UUID correlationId
    ) {
        PayoutRequestedEvent payload = new PayoutRequestedEvent(
                payoutId,
                sourceAccountId,
                userId,
                amount,
                externalBankAccountMasked,
                "REQUESTED"
        );
        return event("PAYOUT", payoutId, PAYOUT_REQUESTED, sourceAccountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity payoutCompleted(
            UUID payoutId,
            UUID sourceAccountId,
            UUID userId,
            MoneyDto amount,
            String providerReference,
            UUID correlationId,
            Instant completedAt
    ) {
        PayoutCompletedEvent payload = new PayoutCompletedEvent(
                payoutId,
                sourceAccountId,
                userId,
                amount,
                providerReference,
                "COMPLETED",
                completedAt
        );
        return event("PAYOUT", payoutId, PAYOUT_COMPLETED, sourceAccountId.toString(), correlationId, null, payload);
    }

    public OutboxEventEntity payoutFailed(
            UUID payoutId,
            UUID sourceAccountId,
            UUID userId,
            MoneyDto amount,
            String failureCode,
            String failureReason,
            UUID correlationId,
            Instant failedAt
    ) {
        PayoutFailedEvent payload = new PayoutFailedEvent(
                payoutId,
                sourceAccountId,
                userId,
                amount,
                failureCode,
                failureReason,
                "FAILED",
                failedAt
        );
        return event("PAYOUT", payoutId, PAYOUT_FAILED, sourceAccountId.toString(), correlationId, null, payload);
    }

    private OutboxEventEntity event(
            String aggregateType,
            UUID aggregateId,
            String eventType,
            String partitionKey,
            UUID correlationId,
            UUID causationId,
            Object payload
    ) {
        Instant now = Instant.now(clock);
        EventEnvelope<Object> envelope = new EventEnvelope<>(
                UUID.randomUUID(),
                eventType,
                1,
                now,
                correlationId,
                causationId,
                PRODUCER,
                payload
        );
        JsonNode envelopeJson = objectMapper.valueToTree(envelope);
        return new OutboxEventEntity(
                envelope.eventId(),
                aggregateType,
                aggregateId,
                eventType,
                envelope.eventVersion(),
                partitionKey,
                envelopeJson,
                now
        );
    }
}
