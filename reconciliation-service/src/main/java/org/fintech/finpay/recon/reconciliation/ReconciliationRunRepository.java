package org.fintech.finpay.recon.reconciliation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReconciliationRunRepository extends JpaRepository<ReconciliationRunEntity, UUID> {
}
