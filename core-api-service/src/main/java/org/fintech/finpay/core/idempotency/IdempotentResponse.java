package org.fintech.finpay.core.idempotency;

import org.springframework.http.HttpStatus;

public record IdempotentResponse<T>(
        T body,
        HttpStatus httpStatus
) {
}
