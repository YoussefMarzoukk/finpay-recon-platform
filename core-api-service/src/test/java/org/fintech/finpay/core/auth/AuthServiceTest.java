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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtTokenService jwtTokenService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtTokenService,
                clock,
                7
        );
    }

    @Test
    void registerCreatesCustomerWithHashedPasswordAndNormalizedEmail() {
        RegisterRequest request = new RegisterRequest(
                "  Youssef Marzouk  ",
                "  YOUSSEF@example.COM ",
                "StrongPassword123!"
        );

        when(userRepository.existsByEmail("youssef@example.com")).thenReturn(false);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<UserEntity> userCaptor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(userCaptor.capture());
        UserEntity savedUser = userCaptor.getValue();

        assertThat(response.userId()).isEqualTo(savedUser.getId());
        assertThat(response.email()).isEqualTo("youssef@example.com");
        assertThat(response.role()).isEqualTo(UserRole.CUSTOMER);

        assertThat(savedUser.getFullName()).isEqualTo("Youssef Marzouk");
        assertThat(savedUser.getEmail()).isEqualTo("youssef@example.com");
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("StrongPassword123!");
        assertThat(passwordEncoder.matches("StrongPassword123!", savedUser.getPasswordHash())).isTrue();
        assertThat(savedUser.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(savedUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(savedUser.getCreatedAt()).isEqualTo(NOW);
        assertThat(savedUser.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Youssef Marzouk",
                "youssef@example.com",
                "StrongPassword123!"
        );

        when(userRepository.existsByEmail("youssef@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessage("Email already exists");

        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void loginReturnsAccessTokenAndStoresHashedRefreshToken() {
        UserEntity user = user("youssef@example.com", "StrongPassword123!");

        when(userRepository.findByEmail("youssef@example.com")).thenReturn(Optional.of(user));
        when(jwtTokenService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtTokenService.accessTokenExpiresInSeconds()).thenReturn(900L);
        when(refreshTokenRepository.save(any(RefreshTokenEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = authService.login(new LoginRequest(
                " YOUSSEF@example.com ",
                "StrongPassword123!"
        ));

        ArgumentCaptor<RefreshTokenEntity> tokenCaptor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshTokenEntity storedToken = tokenCaptor.getValue();

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.expiresInSeconds()).isEqualTo(900L);

        assertThat(storedToken.getUser()).isEqualTo(user);
        assertThat(storedToken.getTokenHash()).isNotEqualTo(response.refreshToken());
        assertThat(storedToken.getExpiresAt()).isEqualTo(NOW.plus(7, ChronoUnit.DAYS));
        assertThat(storedToken.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void loginRejectsInvalidPassword() {
        UserEntity user = user("youssef@example.com", "StrongPassword123!");

        when(userRepository.findByEmail("youssef@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest(
                "youssef@example.com",
                "wrong-password"
        ))).isInstanceOf(BadCredentialsException.class);

        verify(refreshTokenRepository, never()).save(any(RefreshTokenEntity.class));
    }

    @Test
    void refreshReturnsNewAccessTokenAndKeepsExistingRefreshToken() {
        UserEntity user = user("youssef@example.com", "StrongPassword123!");
        RefreshTokenEntity storedRefreshToken = new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                "stored-hash",
                NOW.plus(1, ChronoUnit.DAYS),
                NOW.minus(1, ChronoUnit.DAYS)
        );

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedRefreshToken));
        when(jwtTokenService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtTokenService.accessTokenExpiresInSeconds()).thenReturn(900L);

        LoginResponse response = authService.refresh(new RefreshTokenRequest("valid-refresh-token"));

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        assertThat(response.refreshToken()).isEqualTo("valid-refresh-token");
        assertThat(response.expiresInSeconds()).isEqualTo(900L);
    }

    @Test
    void refreshRejectsRevokedToken() {
        UserEntity user = user("youssef@example.com", "StrongPassword123!");
        RefreshTokenEntity storedRefreshToken = new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                "stored-hash",
                NOW.plus(1, ChronoUnit.DAYS),
                NOW.minus(1, ChronoUnit.DAYS)
        );
        storedRefreshToken.revoke(NOW.minus(1, ChronoUnit.HOURS));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedRefreshToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("revoked-refresh-token")))
                .isInstanceOf(BadCredentialsException.class);

        verify(jwtTokenService, never()).generateAccessToken(any());
    }

    @Test
    void refreshRejectsTokenAtExactExpiryTime() {
        UserEntity user = user("youssef@example.com", "StrongPassword123!");
        RefreshTokenEntity storedRefreshToken = new RefreshTokenEntity(
                UUID.randomUUID(),
                user,
                "stored-hash",
                NOW,
                NOW.minus(7, ChronoUnit.DAYS)
        );

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedRefreshToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("expired-refresh-token")))
                .isInstanceOf(BadCredentialsException.class);

        verify(jwtTokenService, never()).generateAccessToken(any());
    }

    private UserEntity user(String email, String rawPassword) {
        Instant now = NOW.minus(1, ChronoUnit.DAYS);
        return new UserEntity(
                UUID.randomUUID(),
                "Youssef Marzouk",
                email,
                passwordEncoder.encode(rawPassword),
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                now,
                now
        );
    }
}
