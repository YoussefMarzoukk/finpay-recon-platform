package org.fintech.finpay.recon.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CoreSettlementCandidate(
        UUID internalTransactionId,
        String externalReference,
        String transactionType,
        BigDecimal amount,
        String currency,
        String status,
        Instant completedAt
) {
}
