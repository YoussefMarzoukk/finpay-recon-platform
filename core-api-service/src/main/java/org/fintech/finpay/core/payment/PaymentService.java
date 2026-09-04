package org.fintech.finpay.core.payment;

import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.account.AccountRepository;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.idempotency.IdempotentResult;
import org.fintech.finpay.core.idempotency.IdempotencyService;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.fintech.finpay.events.MoneyDto;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final AccountRepository accountRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentValidator paymentValidator;
    private final IdempotencyService idempotencyService;
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventFactory outboxEventFactory;
    private final Clock clock;
    private final Counter createdCounter;
    private final Counter completedCounter;
    private final Counter failedCounter;

    public PaymentService(
            AccountRepository accountRepository,
            PaymentRepository paymentRepository,
            PaymentValidator paymentValidator,
            IdempotencyService idempotencyService,
            OutboxEventRepository outboxEventRepository,
            OutboxEventFactory outboxEventFactory,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.accountRepository = accountRepository;
        this.paymentRepository = paymentRepository;
        this.paymentValidator = paymentValidator;
        this.idempotencyService = idempotencyService;
        this.outboxEventRepository = outboxEventRepository;
        this.outboxEventFactory = outboxEventFactory;
        this.clock = clock;
        this.createdCounter = Counter.builder("payments.created.total").register(meterRegistry);
        this.completedCounter = Counter.builder("payments.completed.total").register(meterRegistry);
        this.failedCounter = Counter.builder("payments.failed.total").register(meterRegistry);
    }

    public IdempotentResponse<PaymentResponse> createPayment(
            UUID userId,
            String idempotencyKey,
            CreatePaymentRequest request
    ) {
        return idempotencyService.executeIdempotently(
                userId,
                idempotencyKey,
                request,
                PaymentResponse.class,
                () -> IdempotentResult.created(processPayment(userId, idempotencyKey.trim(), request))
        );
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID userId, UUID paymentId) {
        return paymentRepository.findByIdAndUserId(paymentId, userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment was not found"));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> searchPayments(
            UUID userId,
            UUID accountId,
            PaymentStatus status,
            Instant fromInclusive,
            Instant toExclusive
    ) {
        return paymentRepository.search(userId, accountId, status, fromInclusive, toExclusive)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    PaymentResponse processPayment(UUID userId, String idempotencyKey, CreatePaymentRequest request) {
        paymentValidator.validateDifferentAccounts(request.sourceAccountId(), request.destinationAccountId());
        BigDecimal amount = paymentValidator.validateAmount(request.amount());
        String currency = paymentValidator.validateCurrency(request.currency());
        Instant now = Instant.now(clock);

        Map<UUID, AccountEntity> lockedAccounts = lockAccounts(request.sourceAccountId(), request.destinationAccountId());
        AccountEntity sourceAccount = lockedAccounts.get(request.sourceAccountId());
        AccountEntity destinationAccount = lockedAccounts.get(request.destinationAccountId());

        paymentValidator.validateSourceOwnership(sourceAccount, userId);
        paymentValidator.validateAccountStatuses(sourceAccount, destinationAccount);
        paymentValidator.validateAccountCurrencies(currency, sourceAccount, destinationAccount);

        if (!paymentValidator.hasSufficientAvailableBalance(sourceAccount, amount)) {
            UUID paymentId = UUID.randomUUID();
            UUID correlationId = UUID.randomUUID();
            PaymentEntity failedPayment = paymentRepository.save(PaymentEntity.failed(
                    paymentId,
                    sourceAccount.getUser(),
                    sourceAccount,
                    destinationAccount,
                    amount,
                    currency,
                    "INSUFFICIENT_FUNDS",
                    "Source account has insufficient available balance",
                    idempotencyKey,
                    correlationId,
                    now
            ));
            outboxEventRepository.save(outboxEventFactory.paymentFailed(
                    paymentId,
                    sourceAccount.getId(),
                    destinationAccount.getId(),
                    userId,
                    new MoneyDto(amount, currency),
                    failedPayment.getFailureCode(),
                    failedPayment.getFailureReason(),
                    correlationId,
                    now
            ));
            failedCounter.increment();
            return toResponse(failedPayment);
        }

        sourceAccount.debit(amount, now);
        destinationAccount.credit(amount, now);

        UUID paymentId = UUID.randomUUID();
        UUID correlationId = UUID.randomUUID();
        PaymentEntity completedPayment = paymentRepository.save(PaymentEntity.completed(
                paymentId,
                sourceAccount.getUser(),
                sourceAccount,
                destinationAccount,
                amount,
                currency,
                idempotencyKey,
                correlationId,
                now
        ));
        MoneyDto eventAmount = new MoneyDto(amount, currency);
        outboxEventRepository.save(outboxEventFactory.paymentCreated(
                paymentId,
                sourceAccount.getId(),
                destinationAccount.getId(),
                userId,
                eventAmount,
                correlationId
        ));
        outboxEventRepository.save(outboxEventFactory.paymentCompleted(
                paymentId,
                sourceAccount.getId(),
                destinationAccount.getId(),
                userId,
                eventAmount,
                correlationId,
                now
        ));
        createdCounter.increment();
        completedCounter.increment();

        return toResponse(completedPayment);
    }

    private Map<UUID, AccountEntity> lockAccounts(UUID sourceAccountId, UUID destinationAccountId) {
        return List.of(sourceAccountId, destinationAccountId)
                .stream()
                .sorted(Comparator.comparing(UUID::toString))
                .map(accountId -> accountRepository.findByIdForUpdate(accountId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found")))
                .collect(Collectors.toMap(AccountEntity::getId, Function.identity()));
    }

    private PaymentResponse toResponse(PaymentEntity payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getStatus(),
                payment.getSourceAccount().getId(),
                payment.getDestinationAccount().getId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getFailureCode(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getCompletedAt(),
                payment.getFailedAt()
        );
    }
}
