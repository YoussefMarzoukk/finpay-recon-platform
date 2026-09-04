package org.fintech.finpay.core.payment.dto;

import org.fintech.finpay.core.payment.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        PaymentStatus status,
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        String currency,
        String failureCode,
        String failureReason,
        Instant createdAt,
        Instant completedAt,
        Instant failedAt
) {
}
