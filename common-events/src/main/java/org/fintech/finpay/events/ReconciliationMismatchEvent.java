package org.fintech.finpay.events;

import java.time.Instant;
import java.util.UUID;

public record ReconciliationMismatchEvent(
        UUID mismatchId,
        UUID reconciliationRunId,
        String mismatchType,
        UUID internalTransactionId,
        String externalReference,
        MoneyDto internalAmount,
        MoneyDto externalAmount,
        String details,
        Instant detectedAt
) {
}
