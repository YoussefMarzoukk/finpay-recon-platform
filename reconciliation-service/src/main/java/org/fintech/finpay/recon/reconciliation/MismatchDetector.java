package org.fintech.finpay.recon.reconciliation;

import org.fintech.finpay.recon.client.CoreSettlementCandidate;
import org.fintech.finpay.recon.settlement.SettlementRecordEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class MismatchDetector {

    public List<DetectedMismatch> detect(
            Collection<SettlementRecordEntity> settlementRecords,
            Collection<CoreSettlementCandidate> internalCandidates
    ) {
        Map<UUID, CoreSettlementCandidate> candidatesByTransactionId = internalCandidates.stream()
                .collect(Collectors.toMap(
                        CoreSettlementCandidate::internalTransactionId,
                        Function.identity(),
                        (left, right) -> left
                ));
        Set<UUID> settlementTransactionIds = settlementRecords.stream()
                .map(SettlementRecordEntity::getInternalTransactionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<DetectedMismatch> mismatches = new ArrayList<>();
        mismatches.addAll(duplicateExternalReferences(settlementRecords));

        for (SettlementRecordEntity settlementRecord : settlementRecords) {
            CoreSettlementCandidate candidate = candidatesByTransactionId.get(settlementRecord.getInternalTransactionId());
            if (candidate == null) {
                mismatches.add(new DetectedMismatch(
                        MismatchType.MISSING_INTERNAL_TRANSACTION,
                        settlementRecord.getInternalTransactionId(),
                        settlementRecord.getExternalReference(),
                        null,
                        settlementRecord.getAmount(),
                        settlementRecord.getCurrency(),
                        "Settlement record has no matching internal transaction"
                ));
                continue;
            }

            compareMatchedRecord(settlementRecord, candidate, mismatches);
        }

        for (CoreSettlementCandidate candidate : internalCandidates) {
            if (!settlementTransactionIds.contains(candidate.internalTransactionId())) {
                mismatches.add(new DetectedMismatch(
                        MismatchType.MISSING_EXTERNAL_SETTLEMENT,
                        candidate.internalTransactionId(),
                        candidate.externalReference(),
                        candidate.amount(),
                        null,
                        candidate.currency(),
                        "Internal transaction has no matching external settlement"
                ));
            }
        }

        return mismatches;
    }

    private void compareMatchedRecord(
            SettlementRecordEntity settlementRecord,
            CoreSettlementCandidate candidate,
            List<DetectedMismatch> mismatches
    ) {
        if (candidate.amount().compareTo(settlementRecord.getAmount()) != 0) {
            mismatches.add(new DetectedMismatch(
                    MismatchType.AMOUNT_MISMATCH,
                    candidate.internalTransactionId(),
                    settlementRecord.getExternalReference(),
                    candidate.amount(),
                    settlementRecord.getAmount(),
                    settlementRecord.getCurrency(),
                    "Internal amount differs from settlement amount"
            ));
        }

        if (!candidate.currency().equals(settlementRecord.getCurrency())) {
            mismatches.add(new DetectedMismatch(
                    MismatchType.CURRENCY_MISMATCH,
                    candidate.internalTransactionId(),
                    settlementRecord.getExternalReference(),
                    candidate.amount(),
                    settlementRecord.getAmount(),
                    settlementRecord.getCurrency(),
                    "Internal currency differs from settlement currency"
            ));
        }

        if (!candidate.status().equals(settlementRecord.getStatus())) {
            mismatches.add(new DetectedMismatch(
                    MismatchType.STATUS_MISMATCH,
                    candidate.internalTransactionId(),
                    settlementRecord.getExternalReference(),
                    candidate.amount(),
                    settlementRecord.getAmount(),
                    settlementRecord.getCurrency(),
                    "Internal status differs from settlement status"
            ));
        }
    }

    private List<DetectedMismatch> duplicateExternalReferences(Collection<SettlementRecordEntity> settlementRecords) {
        Map<String, Long> countsByExternalReference = settlementRecords.stream()
                .collect(Collectors.groupingBy(SettlementRecordEntity::getExternalReference, Collectors.counting()));
        Set<String> alreadyReported = new HashSet<>();

        return settlementRecords.stream()
                .filter(record -> countsByExternalReference.get(record.getExternalReference()) > 1)
                .filter(record -> alreadyReported.add(record.getExternalReference()))
                .map(record -> new DetectedMismatch(
                        MismatchType.DUPLICATE_EXTERNAL_REFERENCE,
                        record.getInternalTransactionId(),
                        record.getExternalReference(),
                        null,
                        record.getAmount(),
                        record.getCurrency(),
                        "External reference appears more than once in settlement file"
                ))
                .toList();
    }
}
