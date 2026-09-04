package org.fintech.finpay.core.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.fintech.finpay.core.account.AccountEntity;
import org.fintech.finpay.core.account.AccountRepository;
import org.fintech.finpay.core.account.AccountType;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.idempotency.IdempotentResult;
import org.fintech.finpay.core.idempotency.IdempotencyService;
import org.fintech.finpay.core.outbox.OutboxEventEntity;
import org.fintech.finpay.core.outbox.OutboxEventFactory;
import org.fintech.finpay.core.outbox.OutboxEventRepository;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");
    private static final String IDEMPOTENCY_KEY = "7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1";

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private OutboxEventFactory outboxEventFactory;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        outboxEventFactory = new OutboxEventFactory(new ObjectMapper(), clock);
        paymentService = new PaymentService(
                accountRepository,
                paymentRepository,
                new PaymentValidator(),
                idempotencyService,
                outboxEventRepository,
                outboxEventFactory,
                clock,
                new SimpleMeterRegistry()
        );
    }

    @Test
    void successfulTransferDebitsSourceAndCreditsDestination() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID destinationAccountId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        UserEntity owner = user(userId, "sender@example.com");
        AccountEntity sourceAccount = account(sourceAccountId, owner, "100.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(destinationAccountId)).thenReturn(Optional.of(destinationAccount));
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.processPayment(userId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("80.00"),
                "EUR",
                "Transfer"
        ));

        assertThat(response.status()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(response.amount()).isEqualByComparingTo("80.00");
        assertThat(response.completedAt()).isEqualTo(NOW);
        assertThat(response.failedAt()).isNull();
        assertThat(sourceAccount.getBalance()).isEqualByComparingTo("20.00");
        assertThat(sourceAccount.getAvailableBalance()).isEqualByComparingTo("20.00");
        assertThat(destinationAccount.getBalance()).isEqualByComparingTo("105.00");
        assertThat(destinationAccount.getAvailableBalance()).isEqualByComparingTo("105.00");
        verify(outboxEventRepository, times(2)).save(any(OutboxEventEntity.class));
    }

    @Test
    void insufficientFundsCreatesFailedPaymentWithoutMovingMoney() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID destinationAccountId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        UserEntity owner = user(userId, "sender@example.com");
        AccountEntity sourceAccount = account(sourceAccountId, owner, "50.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(destinationAccountId)).thenReturn(Optional.of(destinationAccount));
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = paymentService.processPayment(userId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("80.00"),
                "EUR",
                "Transfer"
        ));

        assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(response.failureCode()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(response.failedAt()).isEqualTo(NOW);
        assertThat(response.completedAt()).isNull();
        assertThat(sourceAccount.getBalance()).isEqualByComparingTo("50.00");
        assertThat(destinationAccount.getBalance()).isEqualByComparingTo("25.00");
        ArgumentCaptor<OutboxEventEntity> eventCaptor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository).save(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo(OutboxEventFactory.PAYMENT_FAILED);
    }

    @Test
    void sameSourceAndDestinationAccountIsRejected() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        assertThatThrownBy(() -> paymentService.processPayment(userId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                accountId,
                accountId,
                new BigDecimal("10.00"),
                "EUR",
                "Invalid transfer"
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiException.code()).isEqualTo("SAME_ACCOUNT_TRANSFER");
                });

        verifyNoInteractions(accountRepository, paymentRepository, outboxEventRepository);
    }

    @Test
    void sourceAccountMustBelongToRequester() {
        UUID requesterId = UUID.randomUUID();
        UUID sourceAccountId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID destinationAccountId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        AccountEntity sourceAccount = account(sourceAccountId, user(UUID.randomUUID(), "owner@example.com"), "100.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(destinationAccountId)).thenReturn(Optional.of(destinationAccount));

        assertThatThrownBy(() -> paymentService.processPayment(requesterId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("10.00"),
                "EUR",
                "Unauthorized"
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.code()).isEqualTo("SOURCE_ACCOUNT_ACCESS_DENIED");
                });

        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPaymentDoesNotTouchAccountsWhenIdempotencyReturnsStoredResponse() {
        UUID userId = UUID.randomUUID();
        CreatePaymentRequest request = new CreatePaymentRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "EUR",
                "Duplicate transfer"
        );
        PaymentResponse storedResponse = new PaymentResponse(
                UUID.randomUUID(),
                PaymentStatus.COMPLETED,
                request.sourceAccountId(),
                request.destinationAccountId(),
                request.amount(),
                request.currency(),
                null,
                null,
                NOW,
                NOW,
                null
        );

        when(idempotencyService.executeIdempotently(
                eq(userId),
                eq(IDEMPOTENCY_KEY),
                eq(request),
                eq(PaymentResponse.class),
                anyPaymentOperation()
        )).thenReturn(new IdempotentResponse<>(storedResponse, HttpStatus.CREATED));

        IdempotentResponse<PaymentResponse> response = paymentService.createPayment(userId, IDEMPOTENCY_KEY, request);

        assertThat(response.body()).isEqualTo(storedResponse);
        verifyNoInteractions(accountRepository, paymentRepository, outboxEventRepository);
    }

    @Test
    void locksAccountsInStableOrder() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.fromString("00000000-0000-0000-0000-000000000009");
        UUID destinationAccountId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UserEntity owner = user(userId, "sender@example.com");
        AccountEntity sourceAccount = account(sourceAccountId, owner, "100.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(destinationAccountId)).thenReturn(Optional.of(destinationAccount));
        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.processPayment(userId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("10.00"),
                "EUR",
                "Transfer"
        ));

        InOrder inOrder = inOrder(accountRepository);
        inOrder.verify(accountRepository).findByIdForUpdate(destinationAccountId);
        inOrder.verify(accountRepository).findByIdForUpdate(sourceAccountId);
    }

    @Test
    void savedPaymentIncludesIdempotencyKeyAndCorrelationId() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID destinationAccountId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        UserEntity owner = user(userId, "sender@example.com");
        AccountEntity sourceAccount = account(sourceAccountId, owner, "100.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByIdForUpdate(destinationAccountId)).thenReturn(Optional.of(destinationAccount));
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.processPayment(userId, IDEMPOTENCY_KEY, new CreatePaymentRequest(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("10.00"),
                "EUR",
                "Transfer"
        ));

        ArgumentCaptor<PaymentEntity> paymentCaptor = ArgumentCaptor.forClass(PaymentEntity.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        PaymentEntity savedPayment = paymentCaptor.getValue();

        assertThat(savedPayment.getIdempotencyKey()).isEqualTo(IDEMPOTENCY_KEY);
        assertThat(savedPayment.getCorrelationId()).isNotNull();

        ArgumentCaptor<OutboxEventEntity> eventCaptor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository, times(2)).save(eventCaptor.capture());
        assertThat(eventCaptor.getAllValues())
                .extracting(OutboxEventEntity::getEventType)
                .containsExactly(OutboxEventFactory.PAYMENT_CREATED, OutboxEventFactory.PAYMENT_COMPLETED);
        assertThat(eventCaptor.getAllValues())
                .extracting(OutboxEventEntity::getPartitionKey)
                .containsOnly(sourceAccountId.toString());
    }

    @Test
    void searchPaymentsReturnsRepositoryMatches() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.randomUUID();
        UUID destinationAccountId = UUID.randomUUID();
        AccountEntity sourceAccount = account(sourceAccountId, user(userId, "sender@example.com"), "100.00");
        AccountEntity destinationAccount = account(destinationAccountId, user(UUID.randomUUID(), "recipient@example.com"), "25.00");
        PaymentEntity payment = PaymentEntity.completed(
                UUID.randomUUID(),
                sourceAccount.getUser(),
                sourceAccount,
                destinationAccount,
                new BigDecimal("10.00"),
                "EUR",
                IDEMPOTENCY_KEY,
                UUID.randomUUID(),
                NOW
        );
        Instant from = NOW.minusSeconds(60);
        Instant to = NOW.plusSeconds(60);

        when(paymentRepository.search(userId, sourceAccountId, PaymentStatus.COMPLETED, from, to))
                .thenReturn(List.of(payment));

        List<PaymentResponse> responses = paymentService.searchPayments(
                userId,
                sourceAccountId,
                PaymentStatus.COMPLETED,
                from,
                to
        );

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().paymentId()).isEqualTo(payment.getId());
        assertThat(responses.getFirst().status()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @SuppressWarnings("unchecked")
    private Supplier<IdempotentResult<PaymentResponse>> anyPaymentOperation() {
        return any(Supplier.class);
    }

    private AccountEntity account(UUID accountId, UserEntity owner, String initialBalance) {
        AccountEntity account = new AccountEntity(
                accountId,
                owner,
                "FP-2026-" + accountId.toString().substring(30),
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
