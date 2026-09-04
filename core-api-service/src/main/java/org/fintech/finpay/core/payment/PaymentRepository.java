package org.fintech.finpay.core.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByIdAndUserId(UUID id, UUID userId);

    List<PaymentEntity> findByStatusAndCompletedAtBetween(PaymentStatus status, Instant from, Instant to);

    @Query("""
            select p
            from PaymentEntity p
            where p.user.id = :userId
              and (:accountId is null or p.sourceAccount.id = :accountId or p.destinationAccount.id = :accountId)
              and (:status is null or p.status = :status)
              and (:fromInclusive is null or p.createdAt >= :fromInclusive)
              and (:toExclusive is null or p.createdAt < :toExclusive)
            order by p.createdAt desc
            """)
    List<PaymentEntity> search(
            @Param("userId") UUID userId,
            @Param("accountId") UUID accountId,
            @Param("status") PaymentStatus status,
            @Param("fromInclusive") Instant fromInclusive,
            @Param("toExclusive") Instant toExclusive
    );
}
