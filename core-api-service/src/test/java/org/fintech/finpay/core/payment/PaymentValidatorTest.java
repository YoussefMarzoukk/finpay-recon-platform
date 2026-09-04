package org.fintech.finpay.core.payment;

import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.account.AccountStatus;
import org.fintech.finpay.core.account.AccountType;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentValidatorTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    private PaymentValidator paymentValidator;

    @BeforeEach
    void setUp() {
        paymentValidator = new PaymentValidator();
    }

    @Test
    void sameSourceAndDestinationAccountIsRejected() {
        UUID accountId = UUID.randomUUID();

        assertThatThrownBy(() -> paymentValidator.validateDifferentAccounts(accountId, accountId))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.BAD_REQUEST,
                        "SAME_ACCOUNT_TRANSFER"
                ));
    }

    @Test
    void amountMustBePositiveAndUseTwoDecimalPlaces() {
        assertThat(paymentValidator.validateAmount(new BigDecimal("10.00")))
                .isEqualByComparingTo("10.00");

        assertThatThrownBy(() -> paymentValidator.validateAmount(new BigDecimal("-1.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.BAD_REQUEST,
                        "INVALID_AMOUNT"
                ));

        assertThatThrownBy(() -> paymentValidator.validateAmount(new BigDecimal("1.001")))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.BAD_REQUEST,
                        "INVALID_AMOUNT"
                ));
    }

    @Test
    void currencyMustMatchMvpCurrency() {
        assertThat(paymentValidator.validateCurrency(" eur ")).isEqualTo("EUR");

        assertThatThrownBy(() -> paymentValidator.validateCurrency("USD"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.BAD_REQUEST,
                        "UNSUPPORTED_CURRENCY"
                ));
    }

    @Test
    void sourceAccountMustBelongToRequester() {
        UUID requesterId = UUID.randomUUID();
        AccountEntity sourceAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "EUR", "50.00");

        assertThatThrownBy(() -> paymentValidator.validateSourceOwnership(sourceAccount, requesterId))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.FORBIDDEN,
                        "SOURCE_ACCOUNT_ACCESS_DENIED"
                ));
    }

    @Test
    void accountsMustBeActive() {
        AccountEntity sourceAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "EUR", "50.00");
        AccountEntity destinationAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "EUR", "0.00");
        ReflectionTestUtils.setField(destinationAccount, "status", AccountStatus.FROZEN);

        assertThatThrownBy(() -> paymentValidator.validateAccountStatuses(sourceAccount, destinationAccount))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.CONFLICT,
                        "DESTINATION_ACCOUNT_NOT_ACTIVE"
                ));
    }

    @Test
    void accountCurrenciesMustMatchRequestCurrency() {
        AccountEntity sourceAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "EUR", "50.00");
        AccountEntity destinationAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "USD", "0.00");

        assertThatThrownBy(() -> paymentValidator.validateAccountCurrencies("EUR", sourceAccount, destinationAccount))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertApiException(
                        exception,
                        HttpStatus.BAD_REQUEST,
                        "CURRENCY_MISMATCH"
                ));
    }

    @Test
    void sourceAccountMustHaveSufficientAvailableBalance() {
        AccountEntity sourceAccount = account(UUID.randomUUID(), user(UUID.randomUUID()), "EUR", "50.00");

        assertThat(paymentValidator.hasSufficientAvailableBalance(sourceAccount, new BigDecimal("50.00"))).isTrue();
        assertThat(paymentValidator.hasSufficientAvailableBalance(sourceAccount, new BigDecimal("50.01"))).isFalse();
    }

    private void assertApiException(Throwable exception, HttpStatus status, String code) {
        ApiException apiException = (ApiException) exception;
        assertThat(apiException.status()).isEqualTo(status);
        assertThat(apiException.code()).isEqualTo(code);
    }

    private AccountEntity account(UUID accountId, UserEntity owner, String currency, String initialBalance) {
        AccountEntity account = new AccountEntity(
                accountId,
                owner,
                "FP-2026-" + accountId.toString().substring(30),
                currency,
                AccountType.WALLET,
                NOW,
                NOW
        );
        BigDecimal balance = new BigDecimal(initialBalance);
        if (balance.compareTo(BigDecimal.ZERO) > 0) {
            account.deposit(balance, currency, NOW);
        }
        return account;
    }

    private UserEntity user(UUID userId) {
        return new UserEntity(
                userId,
                "Test User",
                "test@example.com",
                "password-hash",
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                NOW,
                NOW
        );
    }
}
