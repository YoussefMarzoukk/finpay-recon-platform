package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record PayoutCompletedEvent(
        UUID payoutId,
        UUID sourceAccountId,
        UUID userId,
        MoneyDto amount,
        String providerReference,
        String status,
        Instant completedAt
) {
}
