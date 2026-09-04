package org.fintech.finpay.core.idempotency;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKeyEntity, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO idempotency_keys (
                id,
                user_id,
                idempotency_key,
                request_hash,
                locked_until,
                created_at,
                expires_at
            )
            VALUES (
                :id,
                :userId,
                :idempotencyKey,
                :requestHash,
                :lockedUntil,
                :createdAt,
                :expiresAt
            )
            ON CONFLICT (user_id, idempotency_key) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash,
            @Param("lockedUntil") Instant lockedUntil,
            @Param("createdAt") Instant createdAt,
            @Param("expiresAt") Instant expiresAt
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select k
            from IdempotencyKeyEntity k
            where k.userId = :userId
              and k.idempotencyKey = :idempotencyKey
            """)
    Optional<IdempotencyKeyEntity> findByUserIdAndIdempotencyKeyForUpdate(
            @Param("userId") UUID userId,
            @Param("idempotencyKey") String idempotencyKey
    );

    void deleteAllByExpiresAtBefore(Instant cutoff);
}
