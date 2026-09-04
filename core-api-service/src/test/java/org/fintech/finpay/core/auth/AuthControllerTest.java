package org.fintech.finpay.core.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.auth.token.JwtTokenService;
import org.fintech.finpay.core.auth.dto.LoginRequest;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.auth.dto.RefreshTokenRequest;
import org.fintech.finpay.core.auth.dto.RegisterRequest;
import org.fintech.finpay.core.auth.dto.RegisterResponse;
import org.fintech.finpay.core.common.GlobalExceptionHandler;
import org.fintech.finpay.core.config.ClockConfig;
import org.fintech.finpay.core.security.SecurityConfig;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class, JwtTokenService.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment",
        "app.jwt.access-token-minutes=15"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private AuthService authService;

    @Test
    void registerReturnsCreatedUser() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "Youssef Marzouk",
                "youssef@example.com",
                "StrongPassword123!"
        );
        UUID userId = UUID.randomUUID();

        when(authService.register(request)).thenReturn(new RegisterResponse(
                userId,
                "youssef@example.com",
                UserRole.CUSTOMER
        ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("youssef@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void loginReturnsTokens() throws Exception {
        LoginRequest request = new LoginRequest("youssef@example.com", "StrongPassword123!");

        when(authService.login(request)).thenReturn(new LoginResponse(
                "access-token",
                "refresh-token",
                900
        ));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));
    }

    @Test
    void refreshReturnsTokens() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest("refresh-token");

        when(authService.refresh(request)).thenReturn(new LoginResponse(
                "new-access-token",
                "refresh-token",
                900
        ));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900));
    }

    @Test
    void meRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meAcceptsValidJwt() throws Exception {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.parse("2026-08-27T12:00:00Z");
        UserEntity user = new UserEntity(
                userId,
                "Youssef Marzouk",
                "youssef@example.com",
                "hashed-password",
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                now,
                now
        );
        String accessToken = jwtTokenService.generateAccessToken(user);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("youssef@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }
}
