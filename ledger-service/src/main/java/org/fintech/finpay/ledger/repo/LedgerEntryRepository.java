package org.fintech.finpay.ledger.repo;

import org.fintech.finpay.ledger.domain.LedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, UUID> {

    List<LedgerEntryEntity> findByAccountIdOrderByCreatedAtAsc(UUID accountId);

    long countByEventId(UUID eventId);
}
