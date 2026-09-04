package org.fintech.finpay.core.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.common.ApiException;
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
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");
    private static final String IDEMPOTENCY_KEY = "7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1";

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    private ObjectMapper objectMapper;
    private IdempotencyRequestHasher requestHasher;
    private IdempotencyService idempotencyService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        requestHasher = new IdempotencyRequestHasher(objectMapper);
        idempotencyService = new IdempotencyService(
                idempotencyKeyRepository,
                requestHasher,
                objectMapper,
                Clock.fixed(NOW, ZoneOffset.UTC),
                24,
                5
        );
    }

    @Test
    void firstRequestExecutesOperationAndStoresResponse() {
        UUID userId = UUID.randomUUID();
        SampleRequest request = new SampleRequest("external-1", new BigDecimal("25.00"));
        IdempotencyKeyEntity pendingKey = keyEntity(userId, IDEMPOTENCY_KEY, request);
        SampleResponse body = new SampleResponse(UUID.randomUUID(), "COMPLETED");

        when(idempotencyKeyRepository.insertIfAbsent(
                any(UUID.class),
                eq(userId),
                eq(IDEMPOTENCY_KEY),
                anyString(),
                eq(NOW.plus(5, ChronoUnit.MINUTES)),
                eq(NOW),
                eq(NOW.plus(24, ChronoUnit.HOURS))
        )).thenReturn(1);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKeyForUpdate(userId, IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(pendingKey));
        when(idempotencyKeyRepository.save(pendingKey)).thenReturn(pendingKey);

        IdempotentResponse<SampleResponse> response = idempotencyService.executeIdempotently(
                userId,
                IDEMPOTENCY_KEY,
                request,
                SampleResponse.class,
                () -> IdempotentResult.created(body)
        );

        assertThat(response.httpStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.body()).isEqualTo(body);
        assertThat(pendingKey.hasCompletedResponse()).isTrue();
        assertThat(pendingKey.getHttpStatus()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void sameKeyAndSameBodyReturnsStoredResponseWithoutExecutingOperation() {
        UUID userId = UUID.randomUUID();
        SampleRequest request = new SampleRequest("external-1", new BigDecimal("25.00"));
        SampleResponse storedBody = new SampleResponse(UUID.randomUUID(), "COMPLETED");
        IdempotencyKeyEntity storedKey = keyEntity(userId, IDEMPOTENCY_KEY, request);
        storedKey.complete(objectMapper.valueToTree(storedBody), HttpStatus.CREATED.value());
        AtomicInteger operationCalls = new AtomicInteger();

        when(idempotencyKeyRepository.insertIfAbsent(
                any(UUID.class),
                eq(userId),
                eq(IDEMPOTENCY_KEY),
                anyString(),
                eq(NOW.plus(5, ChronoUnit.MINUTES)),
                eq(NOW),
                eq(NOW.plus(24, ChronoUnit.HOURS))
        )).thenReturn(0);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKeyForUpdate(userId, IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(storedKey));

        IdempotentResponse<SampleResponse> response = idempotencyService.executeIdempotently(
                userId,
                IDEMPOTENCY_KEY,
                request,
                SampleResponse.class,
                () -> {
                    operationCalls.incrementAndGet();
                    return IdempotentResult.created(new SampleResponse(UUID.randomUUID(), "DUPLICATE"));
                }
        );

        assertThat(response.httpStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.body()).isEqualTo(storedBody);
        assertThat(operationCalls).hasValue(0);
        verify(idempotencyKeyRepository, never()).save(any());
    }

    @Test
    void sameKeyAndDifferentBodyReturnsConflict() {
        UUID userId = UUID.randomUUID();
        SampleRequest firstRequest = new SampleRequest("external-1", new BigDecimal("25.00"));
        SampleRequest changedRequest = new SampleRequest("external-1", new BigDecimal("30.00"));
        IdempotencyKeyEntity storedKey = keyEntity(userId, IDEMPOTENCY_KEY, firstRequest);

        when(idempotencyKeyRepository.insertIfAbsent(
                any(UUID.class),
                eq(userId),
                eq(IDEMPOTENCY_KEY),
                anyString(),
                eq(NOW.plus(5, ChronoUnit.MINUTES)),
                eq(NOW),
                eq(NOW.plus(24, ChronoUnit.HOURS))
        )).thenReturn(0);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKeyForUpdate(userId, IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(storedKey));

        assertThatThrownBy(() -> idempotencyService.executeIdempotently(
                userId,
                IDEMPOTENCY_KEY,
                changedRequest,
                SampleResponse.class,
                () -> IdempotentResult.created(new SampleResponse(UUID.randomUUID(), "SHOULD_NOT_RUN"))
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiException.code()).isEqualTo("IDEMPOTENCY_CONFLICT");
                });
    }

    @Test
    void missingKeyReturnsBadRequest() {
        UUID userId = UUID.randomUUID();
        SampleRequest request = new SampleRequest("external-1", new BigDecimal("25.00"));

        assertThatThrownBy(() -> idempotencyService.executeIdempotently(
                userId,
                " ",
                request,
                SampleResponse.class,
                () -> IdempotentResult.created(new SampleResponse(UUID.randomUUID(), "SHOULD_NOT_RUN"))
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiException.code()).isEqualTo("MISSING_IDEMPOTENCY_KEY");
                });

        verifyNoInteractions(idempotencyKeyRepository);
    }

    @Test
    void sameKeyWithoutStoredResponseReturnsConflictWhileLocked() {
        UUID userId = UUID.randomUUID();
        SampleRequest request = new SampleRequest("external-1", new BigDecimal("25.00"));
        IdempotencyKeyEntity lockedKey = keyEntity(userId, IDEMPOTENCY_KEY, request);

        when(idempotencyKeyRepository.insertIfAbsent(
                any(UUID.class),
                eq(userId),
                eq(IDEMPOTENCY_KEY),
                anyString(),
                eq(NOW.plus(5, ChronoUnit.MINUTES)),
                eq(NOW),
                eq(NOW.plus(24, ChronoUnit.HOURS))
        )).thenReturn(0);
        when(idempotencyKeyRepository.findByUserIdAndIdempotencyKeyForUpdate(userId, IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(lockedKey));

        assertThatThrownBy(() -> idempotencyService.executeIdempotently(
                userId,
                IDEMPOTENCY_KEY,
                request,
                SampleResponse.class,
                () -> IdempotentResult.created(new SampleResponse(UUID.randomUUID(), "SHOULD_NOT_RUN"))
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiException.code()).isEqualTo("IDEMPOTENCY_IN_PROGRESS");
                });
    }

    private IdempotencyKeyEntity keyEntity(UUID userId, String idempotencyKey, SampleRequest request) {
        return new IdempotencyKeyEntity(
                UUID.randomUUID(),
                userId,
                idempotencyKey,
                requestHasher.hash(request),
                NOW.plus(5, ChronoUnit.MINUTES),
                NOW,
                NOW.plus(24, ChronoUnit.HOURS)
        );
    }

    private record SampleRequest(String externalReference, BigDecimal amount) {
    }

    private record SampleResponse(UUID paymentId, String status) {
    }
}
