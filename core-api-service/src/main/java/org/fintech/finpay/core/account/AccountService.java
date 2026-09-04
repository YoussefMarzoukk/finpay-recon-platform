package org.fintech.finpay.core.account;

import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.account.dto.CreateAccountRequest;
import org.fintech.finpay.core.account.dto.DepositRequest;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.MoneyRules;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRepository;
import org.fintech.finpay.events.MoneyDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(
            AccountRepository accountRepository,
            UserRepository userRepository,
            OutboxEventRepository outboxEventRepository,
            OutboxEventFactory outboxEventFactory,
            Clock clock
    ) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventFactory = outboxEventFactory;
        this.clock = clock;
    }

    @Transactional
    public AccountResponse createAccount(UUID userId, CreateAccountRequest request) {
        String currency = MoneyRules.requireSupportedCurrency(request.currency());
        UserEntity owner = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Authenticated user was not found"));

        Instant now = Instant.now(clock);
        AccountEntity account = new AccountEntity(
                UUID.randomUUID(),
                owner,
                generateAccountNumber(now),
                currency,
                request.accountType(),
                now,
                now
        );

        return toResponse(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID userId, UUID accountId) {
        AccountEntity account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));

        if (!account.isOwnedBy(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_ACCESS_DENIED", "Customer cannot access this account");
        }

        return toResponse(account);
    }

    @Transactional
    public AccountResponse deposit(UUID accountId, DepositRequest request) {
        AccountEntity account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));

        BigDecimal amount = MoneyRules.requirePositiveAmount(request.amount());
        String currency = MoneyRules.requireSupportedCurrency(request.currency());
        Instant now = Instant.now(clock);
        account.deposit(amount, currency, now);
        outboxEventRepository.save(outboxEventFactory.accountDeposited(
                account.getId(),
                account.getUser().getId(),
                new MoneyDto(amount, account.getCurrency()),
                request.description(),
                UUID.randomUUID(),
                now
        ));

        return toResponse(account);
    }

    private String generateAccountNumber(Instant now) {
        int year = ZonedDateTime.ofInstant(now, ZoneOffset.UTC).getYear();

        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = "FP-" + year + "-" + String.format("%06d", secureRandom.nextInt(1_000_000));
            if (!accountRepository.existsByAccountNumber(candidate)) {
                return candidate;
            }
        }

        throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_NUMBER_COLLISION", "Could not allocate a unique account number");
    }

    private AccountResponse toResponse(AccountEntity account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getCurrency(),
                account.getBalance(),
                account.getAvailableBalance(),
                account.getStatus(),
                account.getAccountType(),
                account.getCreatedAt()
        );
    }
}
