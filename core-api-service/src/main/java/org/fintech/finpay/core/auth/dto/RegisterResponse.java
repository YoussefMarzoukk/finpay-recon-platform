package org.fintech.finpay.core.auth.dto;

import org.fintech.finpay.core.user.UserRole;

import java.util.UUID;

public record RegisterResponse(

        UUID userId,
        String email,
        UserRole role

) {



}
