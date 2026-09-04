package org.fintech.finpay.core.payout;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.account.AccountRepository;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.MoneyRules;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.idempotency.IdempotentResult;
import org.fintech.finpay.core.idempotency.IdempotencyService;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.payout.dto.CreatePayoutRequest;
import org.fintech.finpay.core.payout.dto.PayoutResponse;
import org.fintech.finpay.core.payout.external.ExternalPayoutClient;
import org.fintech.finpay.core.payout.external.ExternalPayoutException;
import org.fintech.finpay.core.payout.external.ProviderPayoutRequest;
import org.fintech.finpay.core.payout.external.ProviderPayoutResponse;
import org.fintech.finpay.events.MoneyDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class PayoutService {

    private final AccountRepository accountRepository;
    private final PayoutRepository payoutRepository;
    private final IdempotencyService idempotencyService;
    private final ExternalPayoutClient externalPayoutClient;
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final Clock clock;
    private final Retry payoutRetry;
    private final CircuitBreaker payoutCircuitBreaker;
    private final Counter completedCounter;
    private final Counter failedCounter;

    public PayoutService(
            AccountRepository accountRepository,
            PayoutRepository payoutRepository,
            IdempotencyService idempotencyService,
            ExternalPayoutClient externalPayoutClient,
            OutboxEventRepository outboxEventRepository,
            OutboxEventFactory outboxEventFactory,
            Clock clock,
            MeterRegistry meterRegistry,
            @Value("${app.payout.retry.max-attempts:3}") int maxAttempts,
            @Value("${app.payout.retry.wait-ms:100}") long waitMillis
    ) {
        this.accountRepository = accountRepository;
        this.payoutRepository = payoutRepository;
        this.idempotencyService = idempotencyService;
        this.externalPayoutClient = externalPayoutClient;
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventFactory = outboxEventFactory;
        this.clock = clock;
        this.payoutRetry = Retry.of("external-payout", RetryConfig.custom()
                .maxAttempts(maxAttempts)
                .waitDuration(Duration.ofMillis(waitMillis))
                .retryExceptions(ExternalPayoutException.class)
                .build());
        this.payoutCircuitBreaker = CircuitBreaker.of("external-payout", CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .recordExceptions(ExternalPayoutException.class)
                .build());
        this.completedCounter = Counter.builder("payouts.completed.total").register(meterRegistry);
        this.failedCounter = Counter.builder("payouts.failed.total").register(meterRegistry);
    }

    public IdempotentResponse<PayoutResponse> createPayout(
            UUID userId,
            String idempotencyKey,
            CreatePayoutRequest request
    ) {
        return idempotencyService.executeIdempotently(
                userId,
                idempotencyKey,
                request,
                PayoutResponse.class,
                () -> IdempotentResult.created(processPayout(userId, idempotencyKey.trim(), request))
        );
    }

    @Transactional(readOnly = true)
    public PayoutResponse getPayout(UUID userId, UUID payoutId) {
        return payoutRepository.findByIdAndUserId(payoutId, userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYOUT_NOT_FOUND", "Payout was not found"));
    }

    PayoutResponse processPayout(UUID userId, String idempotencyKey, CreatePayoutRequest request) {
        BigDecimal amount = MoneyRules.requirePositiveAmount(request.amount());
        String currency = MoneyRules.requireSupportedCurrency(request.currency());
        Instant now = Instant.now(clock);
        UUID payoutId = UUID.randomUUID();
        UUID correlationId = UUID.randomUUID();

        AccountEntity sourceAccount = accountRepository.findByIdForUpdate(request.sourceAccountId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));

        if (!sourceAccount.isOwnedBy(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SOURCE_ACCOUNT_ACCESS_DENIED", "Customer cannot debit this source account");
        }

        if (!sourceAccount.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "SOURCE_ACCOUNT_NOT_ACTIVE", "Source account must be active");
        }

        MoneyRules.requireCurrencyMatch(currency, sourceAccount.getCurrency());

        if (sourceAccount.getAvailableBalance().compareTo(amount) < 0) {
            PayoutEntity failedPayout = failedPayout(
                    payoutId,
                    sourceAccount,
                    amount,
                    currency,
                    mask(request.externalBankAccount()),
                    idempotencyKey,
                    correlationId,
                    "INSUFFICIENT_FUNDS",
                    "Source account has insufficient available balance",
                    now
            );
            return toResponse(failedPayout);
        }

        sourceAccount.debit(amount, now);
        PayoutEntity payout = payoutRepository.save(new PayoutEntity(
                payoutId,
                sourceAccount.getUser(),
                sourceAccount,
                amount,
                currency,
                mask(request.externalBankAccount()),
                idempotencyKey,
                correlationId,
                now
        ));
        MoneyDto eventAmount = new MoneyDto(amount, currency);
        outboxEventRepository.save(outboxEventFactory.payoutRequested(
                payoutId,
                sourceAccount.getId(),
                userId,
                eventAmount,
                payout.getExternalBankAccountMasked(),
                correlationId
        ));

        try {
            ProviderPayoutResponse providerResponse = callProviderWithRetry(payoutId, amount, currency, request.externalBankAccount());
            payout.complete(providerResponse.providerReference(), Instant.now(clock));
            outboxEventRepository.save(outboxEventFactory.payoutCompleted(
                    payoutId,
                    sourceAccount.getId(),
                    userId,
                    eventAmount,
                    payout.getProviderReference(),
                    correlationId,
                    payout.getCompletedAt()
            ));
            completedCounter.increment();
        } catch (ExternalPayoutException | CallNotPermittedException exception) {
            sourceAccount.credit(amount, Instant.now(clock));
            payout.fail("PROVIDER_FAILURE", providerFailureMessage(exception), Instant.now(clock));
            outboxEventRepository.save(outboxEventFactory.payoutFailed(
                    payoutId,
                    sourceAccount.getId(),
                    userId,
                    eventAmount,
                    payout.getFailureCode(),
                    payout.getFailureReason(),
                    correlationId,
                    payout.getFailedAt()
            ));
            failedCounter.increment();
        }

        return toResponse(payout);
    }

    private PayoutEntity failedPayout(
            UUID payoutId,
            AccountEntity sourceAccount,
            BigDecimal amount,
            String currency,
            String externalBankAccountMasked,
            String idempotencyKey,
            UUID correlationId,
            String failureCode,
            String failureReason,
            Instant now
    ) {
        PayoutEntity payout = new PayoutEntity(
                payoutId,
                sourceAccount.getUser(),
                sourceAccount,
                amount,
                currency,
                externalBankAccountMasked,
                idempotencyKey,
                correlationId,
                now
        );
        payout.fail(failureCode, failureReason, now);
        PayoutEntity savedPayout = payoutRepository.save(payout);
        outboxEventRepository.save(outboxEventFactory.payoutFailed(
                payoutId,
                sourceAccount.getId(),
                sourceAccount.getUser().getId(),
                new MoneyDto(amount, currency),
                failureCode,
                failureReason,
                correlationId,
                now
        ));
        failedCounter.increment();
        return savedPayout;
    }

    private ProviderPayoutResponse callProviderWithRetry(
            UUID payoutId,
            BigDecimal amount,
            String currency,
            String externalBankAccount
    ) {
        Supplier<ProviderPayoutResponse> supplier = Retry.decorateSupplier(
                payoutRetry,
                () -> externalPayoutClient.createPayout(new ProviderPayoutRequest(
                        payoutId,
                        amount,
                        currency,
                        externalBankAccount
                ))
        );
        return CircuitBreaker.decorateSupplier(payoutCircuitBreaker, supplier).get();
    }

    private String providerFailureMessage(RuntimeException exception) {
        if (exception instanceof CallNotPermittedException) {
            return "External payout provider circuit breaker is open";
        }
        return exception.getMessage();
    }

    private String mask(String externalBankAccount) {
        String compact = externalBankAccount.replaceAll("\\s+", "");
        if (compact.length() <= 4) {
            return "****";
        }
        return "****" + compact.substring(compact.length() - 4);
    }

    private PayoutResponse toResponse(PayoutEntity payout) {
        return new PayoutResponse(
                payout.getId(),
                payout.getStatus(),
                payout.getSourceAccount().getId(),
                payout.getAmount(),
                payout.getCurrency(),
                payout.getExternalBankAccountMasked(),
                payout.getProviderReference(),
                payout.getFailureCode(),
                payout.getFailureReason(),
                payout.getCreatedAt(),
                payout.getCompletedAt(),
                payout.getFailedAt()
        );
    }
}
