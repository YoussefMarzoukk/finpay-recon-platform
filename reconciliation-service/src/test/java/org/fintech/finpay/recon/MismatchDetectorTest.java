package org.fintech.finpay.recon;

import org.fintech.finpay.recon.client.CoreSettlementCandidate;
import org.fintech.finpay.recon.reconciliation.MismatchDetector;
import org.fintech.finpay.recon.reconciliation.MismatchType;
import org.fintech.finpay.recon.settlement.SettlementRecordEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MismatchDetectorTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    private final MismatchDetector mismatchDetector = new MismatchDetector();

    @Test
    void detectsAmountCurrencyStatusMissingAndDuplicateMismatches() {
        UUID amountMismatchId = UUID.randomUUID();
        UUID currencyMismatchId = UUID.randomUUID();
        UUID statusMismatchId = UUID.randomUUID();
        UUID missingInternalId = UUID.randomUUID();
        UUID duplicateId = UUID.randomUUID();
        UUID missingExternalId = UUID.randomUUID();

        List<SettlementRecordEntity> settlementRecords = List.of(
                settlement("EXT-AMOUNT", amountMismatchId, "100.00", "EUR", "COMPLETED"),
                settlement("EXT-CURRENCY", currencyMismatchId, "10.00", "USD", "COMPLETED"),
                settlement("EXT-STATUS", statusMismatchId, "10.00", "EUR", "FAILED"),
                settlement("EXT-MISSING-INTERNAL", missingInternalId, "10.00", "EUR", "COMPLETED"),
                settlement("EXT-DUP", duplicateId, "10.00", "EUR", "COMPLETED"),
                settlement("EXT-DUP", UUID.randomUUID(), "10.00", "EUR", "COMPLETED")
        );
        List<CoreSettlementCandidate> candidates = List.of(
                candidate(amountMismatchId, "100.01", "EUR", "COMPLETED"),
                candidate(currencyMismatchId, "10.00", "EUR", "COMPLETED"),
                candidate(statusMismatchId, "10.00", "EUR", "COMPLETED"),
                candidate(duplicateId, "10.00", "EUR", "COMPLETED"),
                candidate(missingExternalId, "10.00", "EUR", "COMPLETED")
        );

        var mismatches = mismatchDetector.detect(settlementRecords, candidates);

        assertThat(mismatches)
                .extracting(mismatch -> mismatch.mismatchType())
                .contains(
                        MismatchType.AMOUNT_MISMATCH,
                        MismatchType.CURRENCY_MISMATCH,
                        MismatchType.STATUS_MISMATCH,
                        MismatchType.MISSING_INTERNAL_TRANSACTION,
                        MismatchType.MISSING_EXTERNAL_SETTLEMENT,
                        MismatchType.DUPLICATE_EXTERNAL_REFERENCE
                );
    }

    private SettlementRecordEntity settlement(String externalReference, UUID internalTransactionId, String amount, String currency, String status) {
        return new SettlementRecordEntity(
                UUID.randomUUID(),
                externalReference,
                internalTransactionId,
                "PAYMENT",
                new BigDecimal(amount),
                currency,
                status,
                NOW,
                "raw",
                NOW
        );
    }

    private CoreSettlementCandidate candidate(UUID internalTransactionId, String amount, String currency, String status) {
        return new CoreSettlementCandidate(
                internalTransactionId,
                internalTransactionId.toString(),
                "PAYMENT",
                new BigDecimal(amount),
                currency,
                status,
                NOW
        );
    }
}
