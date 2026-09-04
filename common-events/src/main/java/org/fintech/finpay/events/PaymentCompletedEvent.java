package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentCompletedEvent(
        UUID paymentId,
        UUID sourceAccountId,
        UUID destinationAccountId,
        UUID userId,
        MoneyDto amount,
        String status,
        Instant completedAt
) {
}
