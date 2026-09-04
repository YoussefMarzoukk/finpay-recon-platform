package org.fintech.finpay.recon.reconciliation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationMismatchRepository extends JpaRepository<ReconciliationMismatchEntity, UUID> {

    List<ReconciliationMismatchEntity> findByReconciliationRunId(UUID reconciliationRunId);
}
