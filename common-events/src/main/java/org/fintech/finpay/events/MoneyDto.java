package org.fintech.finpay.events;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record MoneyDto(
        BigDecimal amount,
        String currency
) {

    public MoneyDto {
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
