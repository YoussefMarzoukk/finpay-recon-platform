package org.fintech.finpay.core.payment;

import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.MoneyRules;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Component
public class PaymentValidator {

    public void validateDifferentAccounts(UUID sourceAccountId, UUID destinationAccountId) {
        if (Objects.equals(sourceAccountId, destinationAccountId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_ACCOUNT_TRANSFER", "Source and destination accounts must be different");
        }
    }

    public BigDecimal validateAmount(BigDecimal amount) {
        return MoneyRules.requirePositiveAmount(amount);
    }

    public String validateCurrency(String currency) {
        return MoneyRules.requireSupportedCurrency(currency);
    }

    public void validateSourceOwnership(AccountEntity sourceAccount, UUID userId) {
        if (!sourceAccount.isOwnedBy(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SOURCE_ACCOUNT_ACCESS_DENIED", "Customer cannot debit this source account");
        }
    }

    public void validateAccountStatuses(AccountEntity sourceAccount, AccountEntity destinationAccount) {
        if (!sourceAccount.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "SOURCE_ACCOUNT_NOT_ACTIVE", "Source account must be active");
        }

        if (!destinationAccount.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "DESTINATION_ACCOUNT_NOT_ACTIVE", "Destination account must be active");
        }
    }

    public void validateAccountCurrencies(String currency, AccountEntity sourceAccount, AccountEntity destinationAccount) {
        MoneyRules.requireCurrencyMatch(currency, sourceAccount.getCurrency());
        MoneyRules.requireCurrencyMatch(currency, destinationAccount.getCurrency());
    }

    public boolean hasSufficientAvailableBalance(AccountEntity sourceAccount, BigDecimal amount) {
        return sourceAccount.getAvailableBalance().compareTo(amount) >= 0;
    }
}
