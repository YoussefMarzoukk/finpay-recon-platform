package org.fintech.finpay.core.auth;


import org.fintech.finpay.core.auth.dto.RegisterRequest;
import org.fintech.finpay.core.auth.dto.RegisterResponse;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRepository;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)){
            throw new IllegalArgumentException("Email already exists");
        }
        Instant now = Instant.now(clock);
        UserEntity user = new UserEntity(
                UUID.randomUUID(),
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                now,
                now
        );

        UserEntity savedUser = userRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
