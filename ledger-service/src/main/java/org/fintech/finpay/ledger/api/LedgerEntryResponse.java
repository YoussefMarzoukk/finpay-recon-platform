package org.fintech.finpay.ledger.api;

import org.fintech.finpay.ledger.domain.LedgerDirection;
import org.fintech.finpay.ledger.domain.LedgerEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID entryId,
        UUID accountId,
        UUID transactionId,
        LedgerEntryType transactionType,
        LedgerDirection direction,
        BigDecimal amount,
        String currency,
        String description,
        UUID eventId,
        UUID correlationId,
        Instant createdAt
) {
}
