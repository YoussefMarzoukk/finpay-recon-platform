package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record AuditEvent(
        UUID aggregateId,
        String aggregateType,
        String eventType,
        String description,
        UUID accountId,
        MoneyDto amount,
        Instant occurredAt
) {
}
