package org.fintech.finpay.recon.reconciliation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReconciliationMismatchResponse(
        UUID mismatchId,
        UUID runId,
        MismatchType mismatchType,
        UUID internalTransactionId,
        String externalReference,
        BigDecimal internalAmount,
        BigDecimal externalAmount,
        String currency,
        String details,
        boolean resolved,
        Instant createdAt
) {
}
