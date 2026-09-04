package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(
        UUID paymentId,
        UUID sourceAccountId,
        UUID destinationAccountId,
        UUID userId,
        MoneyDto amount,
        String status,
        String failureCode,
        String failureReason,
        Instant failedAt
) {
}
