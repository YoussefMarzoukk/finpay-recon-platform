package org.fintech.finpay.core.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private static final int MIN_KEY_LENGTH = 20;
    private static final int MAX_KEY_LENGTH = 255;

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final IdempotencyRequestHasher requestHasher;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Duration ttl;
    private final Duration lockDuration;

    public IdempotencyService(
            IdempotencyKeyRepository idempotencyKeyRepository,
            IdempotencyRequestHasher requestHasher,
            ObjectMapper objectMapper,
            Clock clock,
            @Value("${app.idempotency.ttl-hours}") long ttlHours,
            @Value("${app.idempotency.lock-minutes}") long lockMinutes
    ) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.requestHasher = requestHasher;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.ttl = Duration.ofHours(ttlHours);
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    @Transactional
    public <T> IdempotentResponse<T> executeIdempotently(
            UUID userId,
            String idempotencyKey,
            Object requestBody,
            Class<T> responseType,
            Supplier<IdempotentResult<T>> operation
    ) {
        String normalizedKey = normalizeKey(idempotencyKey);
        String requestHash = requestHasher.hash(requestBody);
        Instant now = Instant.now(clock);

        int inserted = idempotencyKeyRepository.insertIfAbsent(
                UUID.randomUUID(),
                userId,
                normalizedKey,
                requestHash,
                now.plus(lockDuration),
                now,
                now.plus(ttl)
        );

        IdempotencyKeyEntity idempotencyKeyEntity = idempotencyKeyRepository
                .findByUserIdAndIdempotencyKeyForUpdate(userId, normalizedKey)
                .orElseThrow(() -> new IllegalStateException("Idempotency key was not persisted"));

        if (inserted == 0) {
            return handleExistingKey(idempotencyKeyEntity, userId, normalizedKey, now, requestHash, responseType, operation);
        }

        return executeAndStore(idempotencyKeyEntity, responseType, operation);
    }

    private <T> IdempotentResponse<T> handleExistingKey(
            IdempotencyKeyEntity existingKey,
            UUID userId,
            String idempotencyKey,
            Instant now,
            String requestHash,
            Class<T> responseType,
            Supplier<IdempotentResult<T>> operation
    ) {
        if (existingKey.isExpired(now)) {
            idempotencyKeyRepository.delete(existingKey);
            idempotencyKeyRepository.flush();
            IdempotencyKeyEntity replacementKey = new IdempotencyKeyEntity(
                    UUID.randomUUID(),
                    userId,
                    idempotencyKey,
                    requestHash,
                    now.plus(lockDuration),
                    now,
                    now.plus(ttl)
            );
            idempotencyKeyRepository.saveAndFlush(replacementKey);
            return executeAndStore(replacementKey, responseType, operation);
        }

        if (existingKey.hasDifferentRequestHash(requestHash)) {
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "Idempotency key was already used with a different request body");
        }

        if (existingKey.hasCompletedResponse()) {
            return storedResponse(existingKey, responseType);
        }

        if (existingKey.isLocked(now)) {
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_IN_PROGRESS", "An operation with this idempotency key is still in progress");
        }

        return executeAndStore(existingKey, responseType, operation);
    }

    private <T> IdempotentResponse<T> executeAndStore(
            IdempotencyKeyEntity idempotencyKeyEntity,
            Class<T> responseType,
            Supplier<IdempotentResult<T>> operation
    ) {
        IdempotentResult<T> result = operation.get();
        idempotencyKeyEntity.complete(objectMapper.valueToTree(result.body()), result.httpStatus().value());
        idempotencyKeyRepository.save(idempotencyKeyEntity);

        return new IdempotentResponse<>(responseType.cast(result.body()), result.httpStatus());
    }

    private <T> IdempotentResponse<T> storedResponse(IdempotencyKeyEntity existingKey, Class<T> responseType) {
        try {
            return new IdempotentResponse<>(
                    objectMapper.treeToValue(existingKey.getResponseBody(), responseType),
                    HttpStatus.valueOf(existingKey.getHttpStatus())
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored idempotency response cannot be deserialized", exception);
        }
    }

    private String normalizeKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required");
        }

        String normalizedKey = idempotencyKey.trim();
        if (normalizedKey.length() < MIN_KEY_LENGTH || normalizedKey.length() > MAX_KEY_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY", "Idempotency-Key length must be between 20 and 255 characters");
        }

        return normalizedKey;
    }
}
