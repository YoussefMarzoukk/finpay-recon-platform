package org.fintech.finpay.recon.reconciliation;

import java.time.Instant;
import java.util.UUID;

public record ReconciliationRunResponse(
        UUID runId,
        ReconciliationRunStatus status,
        int totalRecords,
        int mismatchCount,
        Instant startedAt,
        Instant completedAt
) {
}
