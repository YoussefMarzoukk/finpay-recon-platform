package org.fintech.finpay.core.payout.dto;

import org.fintech.finpay.core.payout.PayoutStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PayoutResponse(
        UUID payoutId,
        PayoutStatus status,
        UUID sourceAccountId,
        BigDecimal amount,
        String currency,
        String externalBankAccountMasked,
        String providerReference,
        String failureCode,
        String failureReason,
        Instant createdAt,
        Instant completedAt,
        Instant failedAt
) {
}
