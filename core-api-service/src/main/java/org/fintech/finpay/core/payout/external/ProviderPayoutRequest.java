package org.fintech.finpay.core.payout.external;

import java.math.BigDecimal;
import java.util.UUID;

public record ProviderPayoutRequest(
        UUID payoutId,
        BigDecimal amount,
        String currency,
        String externalBankAccount
) {
}
