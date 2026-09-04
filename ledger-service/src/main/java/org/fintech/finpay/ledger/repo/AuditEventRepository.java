package org.fintech.finpay.ledger.repo;

import org.fintech.finpay.ledger.domain.AuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID> {

    long countByEventId(UUID eventId);
}
