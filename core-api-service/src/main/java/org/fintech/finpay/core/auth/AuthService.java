package org.fintech.finpay.core.auth;

import org.fintech.finpay.core.auth.dto.LoginRequest;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.auth.dto.RefreshTokenRequest;
import org.fintech.finpay.core.auth.dto.RegisterRequest;
import org.fintech.finpay.core.auth.dto.RegisterResponse;
import org.fintech.finpay.core.auth.token.JwtTokenService;
import org.fintech.finpay.core.refresh.RefreshTokenEntity;
import org.fintech.finpay.core.refresh.RefreshTokenRepository;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRepository;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final Clock clock;
    private final long refreshTokenDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            Clock clock,
            @Value("${app.jwt.refresh-token-days}") long refreshTokenDays
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.clock = clock;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("Email already exists");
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

    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(this::invalidCredentials);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw invalidCredentials();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        return issueTokens(user);
    }

    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        Instant now = Instant.now(clock);

        RefreshTokenEntity refreshToken = refreshTokenRepository.findByTokenHash(hashRefreshToken(request.refreshToken()))
                .orElseThrow(this::invalidCredentials);

        if (refreshToken.isRevoked() || refreshToken.isExpired(now)) {
            throw invalidCredentials();
        }

        return new LoginResponse(
                jwtTokenService.generateAccessToken(refreshToken.getUser()),
                request.refreshToken(),
                jwtTokenService.accessTokenExpiresInSeconds()
        );
    }

    private LoginResponse issueTokens(UserEntity user) {
        String refreshToken = generateRefreshToken();
        Instant now = Instant.now(clock);

        refreshTokenRepository.save(new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                hashRefreshToken(refreshToken),
                now.plus(refreshTokenDays, ChronoUnit.DAYS),
                now
        ));

        return new LoginResponse(
                jwtTokenService.generateAccessToken(user),
                refreshToken,
                jwtTokenService.accessTokenExpiresInSeconds()
        );
    }

    private String generateRefreshToken() {
        byte[] tokenBytes = new byte[64];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private String hashRefreshToken(String refreshToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private BadCredentialsException invalidCredentials() {
        return new BadCredentialsException("Invalid email or password");
    }
}
