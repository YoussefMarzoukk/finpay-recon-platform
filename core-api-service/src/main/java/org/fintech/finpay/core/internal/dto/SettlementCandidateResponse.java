package org.fintech.finpay.core.internal.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SettlementCandidateResponse(
        UUID internalTransactionId,
        String externalReference,
        String transactionType,
        BigDecimal amount,
        String currency,
        String status,
        Instant completedAt
) {
}
