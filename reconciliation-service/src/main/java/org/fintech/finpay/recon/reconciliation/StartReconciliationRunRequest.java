package org.fintech.finpay.recon.reconciliation;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record StartReconciliationRunRequest(
        @NotNull
        Instant from,

        @NotNull
        Instant to
) {
}
