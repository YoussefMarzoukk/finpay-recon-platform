package org.fintech.finpay.core.payout;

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
import org.fintech.finpay.core.payout.dto.CreatePayoutRequest;
import org.fintech.finpay.core.payout.dto.PayoutResponse;
import org.fintech.finpay.core.payout.external.ExternalPayoutClient;
import org.fintech.finpay.core.payout.external.ExternalPayoutException;
import org.fintech.finpay.core.payout.external.ProviderPayoutResponse;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");
    private static final String IDEMPOTENCY_KEY = "741277f7-f875-4cdb-b761-ec63b47aeccb";

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PayoutRepository payoutRepository;

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private ExternalPayoutClient externalPayoutClient;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private PayoutService payoutService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        payoutService = new PayoutService(
                accountRepository,
                payoutRepository,
                idempotencyService,
                externalPayoutClient,
                outboxEventRepository,
                new OutboxEventFactory(new ObjectMapper(), clock),
                clock,
                new SimpleMeterRegistry(),
                2,
                1
        );
    }

    @Test
    void successfulPayoutDeductsFundsAndPublishesRequestedAndCompletedEvents() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.randomUUID();
        AccountEntity sourceAccount = account(sourceAccountId, user(userId), "100.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(payoutRepository.save(any(PayoutEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(externalPayoutClient.createPayout(any())).thenReturn(new ProviderPayoutResponse("BANK-REF-123456"));

        PayoutResponse response = payoutService.processPayout(userId, IDEMPOTENCY_KEY, request(sourceAccountId, "40.00"));

        assertThat(response.status()).isEqualTo(PayoutStatus.COMPLETED);
        assertThat(response.providerReference()).isEqualTo("BANK-REF-123456");
        assertThat(response.externalBankAccountMasked()).isEqualTo("****3000");
        assertThat(sourceAccount.getBalance()).isEqualByComparingTo("60.00");

        ArgumentCaptor<OutboxEventEntity> eventCaptor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository, times(2)).save(eventCaptor.capture());
        assertThat(eventCaptor.getAllValues())
                .extracting(OutboxEventEntity::getEventType)
                .containsExactly(OutboxEventFactory.PAYOUT_REQUESTED, OutboxEventFactory.PAYOUT_COMPLETED);
        assertThat(eventCaptor.getAllValues())
                .extracting(OutboxEventEntity::getPartitionKey)
                .containsOnly(sourceAccountId.toString());
    }

    @Test
    void providerFailureRetriesAndRefundsFunds() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.randomUUID();
        AccountEntity sourceAccount = account(sourceAccountId, user(userId), "100.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(payoutRepository.save(any(PayoutEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(externalPayoutClient.createPayout(any()))
                .thenThrow(new ExternalPayoutException("provider unavailable"));

        PayoutResponse response = payoutService.processPayout(userId, IDEMPOTENCY_KEY, request(sourceAccountId, "40.00"));

        assertThat(response.status()).isEqualTo(PayoutStatus.FAILED);
        assertThat(response.failureCode()).isEqualTo("PROVIDER_FAILURE");
        assertThat(sourceAccount.getBalance()).isEqualByComparingTo("100.00");
        verify(externalPayoutClient, times(2)).createPayout(any());

        ArgumentCaptor<OutboxEventEntity> eventCaptor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxEventRepository, times(2)).save(eventCaptor.capture());
        assertThat(eventCaptor.getAllValues())
                .extracting(OutboxEventEntity::getEventType)
                .containsExactly(OutboxEventFactory.PAYOUT_REQUESTED, OutboxEventFactory.PAYOUT_FAILED);
    }

    @Test
    void insufficientFundsCreatesFailedPayoutWithoutProviderCall() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccountId = UUID.randomUUID();
        AccountEntity sourceAccount = account(sourceAccountId, user(userId), "10.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
        when(payoutRepository.save(any(PayoutEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayoutResponse response = payoutService.processPayout(userId, IDEMPOTENCY_KEY, request(sourceAccountId, "40.00"));

        assertThat(response.status()).isEqualTo(PayoutStatus.FAILED);
        assertThat(response.failureCode()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(sourceAccount.getBalance()).isEqualByComparingTo("10.00");
        verifyNoInteractions(externalPayoutClient);
        verify(outboxEventRepository).save(any(OutboxEventEntity.class));
    }

    @Test
    void sourceAccountMustBelongToRequester() {
        UUID requesterId = UUID.randomUUID();
        UUID sourceAccountId = UUID.randomUUID();
        AccountEntity sourceAccount = account(sourceAccountId, user(UUID.randomUUID()), "100.00");

        when(accountRepository.findByIdForUpdate(sourceAccountId)).thenReturn(Optional.of(sourceAccount));

        assertThatThrownBy(() -> payoutService.processPayout(requesterId, IDEMPOTENCY_KEY, request(sourceAccountId, "40.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.code()).isEqualTo("SOURCE_ACCOUNT_ACCESS_DENIED");
                });

        verify(payoutRepository, never()).save(any());
        verifyNoInteractions(externalPayoutClient, outboxEventRepository);
    }

    @Test
    void createPayoutDoesNotTouchAccountsWhenIdempotencyReturnsStoredResponse() {
        UUID userId = UUID.randomUUID();
        CreatePayoutRequest request = request(UUID.randomUUID(), "40.00");
        PayoutResponse storedResponse = new PayoutResponse(
                UUID.randomUUID(),
                PayoutStatus.COMPLETED,
                request.sourceAccountId(),
                request.amount(),
                request.currency(),
                "****3000",
                "BANK-REF-123456",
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
                eq(PayoutResponse.class),
                anyPayoutOperation()
        )).thenReturn(new IdempotentResponse<>(storedResponse, HttpStatus.CREATED));

        IdempotentResponse<PayoutResponse> response = payoutService.createPayout(userId, IDEMPOTENCY_KEY, request);

        assertThat(response.body()).isEqualTo(storedResponse);
        verifyNoInteractions(accountRepository, payoutRepository, externalPayoutClient, outboxEventRepository);
    }

    @SuppressWarnings("unchecked")
    private Supplier<IdempotentResult<PayoutResponse>> anyPayoutOperation() {
        return any(Supplier.class);
    }

    private CreatePayoutRequest request(UUID sourceAccountId, String amount) {
        return new CreatePayoutRequest(
                sourceAccountId,
                new BigDecimal(amount),
                "EUR",
                "DE89370400440532013000"
        );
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
