package org.fintech.finpay.core.idempotency;

import org.springframework.http.HttpStatus;

public record IdempotentResult<T>(
        T body,
        HttpStatus httpStatus
) {

    public static <T> IdempotentResult<T> created(T body) {
        return new IdempotentResult<>(body, HttpStatus.CREATED);
    }
}
