package org.fintech.finpay.recon;

import java.time.Instant;

public record ApiError(
        String code,
        String message,
        Instant timestamp
) {
}
