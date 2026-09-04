package org.fintech.finpay.core.payout;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<PayoutEntity, UUID> {

    Optional<PayoutEntity> findByIdAndUserId(UUID id, UUID userId);

    List<PayoutEntity> findByStatusAndCompletedAtBetween(PayoutStatus status, Instant from, Instant to);
}
