package org.fintech.finpay.recon.settlement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SettlementRecordRepository extends JpaRepository<SettlementRecordEntity, UUID> {

    List<SettlementRecordEntity> findBySettledAtBetween(Instant from, Instant to);
}
