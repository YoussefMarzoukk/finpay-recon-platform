package org.fintech.finpay.core.account.dto;

import org.fintech.finpay.core.account.AccountStatus;
import org.fintech.finpay.core.account.AccountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID accountId,
        String accountNumber,
        String currency,
        BigDecimal balance,
        BigDecimal availableBalance,
        AccountStatus status,
        AccountType accountType,
        Instant createdAt
) {
}
