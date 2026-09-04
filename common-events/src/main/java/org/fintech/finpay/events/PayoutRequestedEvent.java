package org.fintech.finpay.events;

import java.util.UUID;

public record PayoutRequestedEvent(
        UUID payoutId,
        UUID sourceAccountId,
        UUID userId,
        MoneyDto amount,
        String externalBankAccountMasked,
        String status
) {
}
