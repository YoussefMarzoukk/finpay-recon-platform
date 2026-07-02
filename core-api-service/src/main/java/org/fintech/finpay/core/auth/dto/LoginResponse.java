package org.fintech.finpay.core.auth.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds
) {
}
