package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record PayoutFailedEvent(
        UUID payoutId,
        UUID sourceAccountId,
        UUID userId,
        MoneyDto amount,
        String failureCode,
        String failureReason,
        String status,
        Instant failedAt
) {
}
