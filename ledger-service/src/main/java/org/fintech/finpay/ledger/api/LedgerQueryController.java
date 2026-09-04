package org.fintech.finpay.ledger.api;

import org.fintech.finpay.ledger.domain.LedgerEntryEntity;
import org.fintech.finpay.ledger.repo.LedgerEntryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerQueryController {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerQueryController(LedgerEntryRepository ledgerEntryRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @GetMapping("/accounts/{accountId}/entries")
    public List<LedgerEntryResponse> getAccountLedger(@PathVariable UUID accountId) {
        return ledgerEntryRepository.findByAccountIdOrderByCreatedAtAsc(accountId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private LedgerEntryResponse toResponse(LedgerEntryEntity entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getAccountId(),
                entry.getTransactionId(),
                entry.getTransactionType(),
                entry.getDirection(),
                entry.getAmount(),
                entry.getCurrency(),
                entry.getDescription(),
                entry.getEventId(),
                entry.getCorrelationId(),
                entry.getCreatedAt()
        );
    }
}
