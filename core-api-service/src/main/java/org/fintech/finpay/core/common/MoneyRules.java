package org.fintech.finpay.core.common;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class MoneyRules {

    public static final String SUPPORTED_CURRENCY = "EUR";
    public static final BigDecimal ZERO = new BigDecimal("0.00");

    private MoneyRules() {
    }

    public static BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Amount must be positive");
        }

        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Amount must use at most two decimal places");
        }
    }

    public static String requireSupportedCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENCY", "Currency is required");
        }

        String normalizedCurrency = currency.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_CURRENCY.equals(normalizedCurrency)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_CURRENCY", "Only EUR accounts are supported in the MVP");
        }

        return normalizedCurrency;
    }

    public static void requireCurrencyMatch(String expectedCurrency, String actualCurrency) {
        if (!expectedCurrency.equals(actualCurrency)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CURRENCY_MISMATCH", "Currency does not match the account currency");
        }
    }

    public static BigDecimal normalizeBalance(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
