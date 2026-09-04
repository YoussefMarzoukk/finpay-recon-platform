package org.fintech.finpay.core.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.fintech.finpay.core.account.AccountType;

public record CreateAccountRequest(
        @NotBlank
        @Size(min = 3, max = 3)
        String currency,

        @NotNull
        AccountType accountType
) {
}
