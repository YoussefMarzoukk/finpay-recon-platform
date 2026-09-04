package org.fintech.finpay.events;

import java.util.UUID;

public record PaymentCreatedEvent(
        UUID paymentId,
        UUID sourceAccountId,
        UUID destinationAccountId,
        UUID userId,
        MoneyDto amount,
        String status
) {
}
