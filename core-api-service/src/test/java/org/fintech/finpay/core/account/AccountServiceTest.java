package org.fintech.finpay.core.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.account.dto.CreateAccountRequest;
import org.fintech.finpay.core.account.dto.DepositRequest;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.outbox.OutboxEventEntity;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRepository;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private AccountService accountService;
    private OutboxEventFactory outboxEventFactory;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        outboxEventFactory = new OutboxEventFactory(new ObjectMapper(), clock);
        accountService = new AccountService(
                accountRepository,
                userRepository,
                outboxEventRepository,
                outboxEventFactory,
                clock
        );
    }

    @Test
    void createAccountReturnsActiveZeroBalanceAccount() {
        UUID userId = UUID.randomUUID();
        UserEntity owner = user(userId, "youssef@example.com");

        when(userRepository.findById(userId)).thenReturn(Optional.of(owner));
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(accountRepository.save(any(AccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = accountService.createAccount(userId, new CreateAccountRequest("eur", AccountType.WALLET));

        assertThat(response.accountId()).isNotNull();
        assertThat(response.accountNumber()).startsWith("FP-2026-");
        assertThat(response.currency()).isEqualTo("EUR");
        assertThat(response.balance()).isEqualByComparingTo("0.00");
        assertThat(response.availableBalance()).isEqualByComparingTo("0.00");
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.accountType()).isEqualTo(AccountType.WALLET);
        assertThat(response.createdAt()).isEqualTo(NOW);
    }

    @Test
    void depositIncreasesBalanceAndAvailableBalance() {
        UUID accountId = UUID.randomUUID();
        AccountEntity account = account(accountId, user(UUID.randomUUID(), "owner@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(accountId)).thenReturn(Optional.of(account));

        var response = accountService.deposit(accountId, new DepositRequest(
                new BigDecimal("75.00"),
                "EUR",
                "Initial funding"
        ));

        assertThat(response.balance()).isEqualByComparingTo("100.00");
        assertThat(response.availableBalance()).isEqualByComparingTo("100.00");
        verify(outboxEventRepository).save(any(OutboxEventEntity.class));
    }

    @Test
    void depositRejectsNegativeAmount() {
        UUID accountId = UUID.randomUUID();
        AccountEntity account = account(accountId, user(UUID.randomUUID(), "owner@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.deposit(accountId, new DepositRequest(
                new BigDecimal("-1.00"),
                "EUR",
                "Invalid"
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiException.code()).isEqualTo("INVALID_AMOUNT");
                });
    }

    @Test
    void getAccountRejectsAnotherCustomersAccount() {
        UUID requesterId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        AccountEntity account = account(accountId, user(UUID.randomUUID(), "owner@example.com"), "0.00");

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.getAccount(requesterId, accountId))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.code()).isEqualTo("ACCOUNT_ACCESS_DENIED");
                });
    }

    @Test
    void createAccountRejectsUnsupportedCurrency() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> accountService.createAccount(userId, new CreateAccountRequest("USD", AccountType.WALLET)))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiException.code()).isEqualTo("UNSUPPORTED_CURRENCY");
                });

        verify(userRepository, never()).findById(any());
    }

    private AccountEntity account(UUID accountId, UserEntity owner, String initialBalance) {
        AccountEntity account = new AccountEntity(
                accountId,
                owner,
                "FP-2026-000001",
                "EUR",
                AccountType.WALLET,
                NOW,
                NOW
        );
        BigDecimal balance = new BigDecimal(initialBalance);
        if (balance.compareTo(BigDecimal.ZERO) > 0) {
            account.deposit(balance, "EUR", NOW);
        }
        return account;
    }

    private UserEntity user(UUID userId, String email) {
        return new UserEntity(
                userId,
                "Test User",
                email,
                "password-hash",
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                NOW,
                NOW
        );
    }
}
