package org.fintech.finpay.recon.reconciliation;

import java.math.BigDecimal;
import java.util.UUID;

public record DetectedMismatch(
        MismatchType mismatchType,
        UUID internalTransactionId,
        String externalReference,
        BigDecimal internalAmount,
        BigDecimal externalAmount,
        String currency,
        String details
) {
}
