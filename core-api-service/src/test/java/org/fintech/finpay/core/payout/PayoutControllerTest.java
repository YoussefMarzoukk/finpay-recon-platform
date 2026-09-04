package org.fintech.finpay.core.payout;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.auth.token.JwtTokenService;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.GlobalExceptionHandler;
import org.fintech.finpay.core.config.ClockConfig;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.payout.dto.CreatePayoutRequest;
import org.fintech.finpay.core.payout.dto.PayoutResponse;
import org.fintech.finpay.core.security.SecurityConfig;
import org.fintech.finpay.core.user.UserEntity;
import org.fintech.finpay.core.user.UserRole;
import org.fintech.finpay.core.user.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PayoutController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class, JwtTokenService.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment",
        "app.jwt.access-token-minutes=15"
})
class PayoutControllerTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");
    private static final String IDEMPOTENCY_KEY = "741277f7-f875-4cdb-b761-ec63b47aeccb";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private PayoutService payoutService;

    @Test
    void createPayoutReturnsCreated() throws Exception {
        UUID userId = UUID.randomUUID();
        CreatePayoutRequest request = request();
        UUID payoutId = UUID.randomUUID();

        when(payoutService.createPayout(userId, IDEMPOTENCY_KEY, request)).thenReturn(new IdempotentResponse<>(
                new PayoutResponse(
                        payoutId,
                        PayoutStatus.COMPLETED,
                        request.sourceAccountId(),
                        request.amount(),
                        request.currency(),
                        "****3000",
                        "BANK-REF-123456",
                        null,
                        null,
                        NOW,
                        NOW,
                        null
                ),
                HttpStatus.CREATED
        ));

        mockMvc.perform(post("/api/v1/payouts")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .header("Idempotency-Key", IDEMPOTENCY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payoutId").value(payoutId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.providerReference").value("BANK-REF-123456"))
                .andExpect(jsonPath("$.externalBankAccountMasked").value("****3000"));
    }

    @Test
    void createPayoutWithoutIdempotencyKeyReturnsBadRequest() throws Exception {
        UUID userId = UUID.randomUUID();
        CreatePayoutRequest request = request();

        when(payoutService.createPayout(eq(userId), isNull(), eq(request)))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required"));

        mockMvc.perform(post("/api/v1/payouts")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_IDEMPOTENCY_KEY"));
    }

    private CreatePayoutRequest request() {
        return new CreatePayoutRequest(
                UUID.randomUUID(),
                new BigDecimal("40.00"),
                "EUR",
                "DE89370400440532013000"
        );
    }

    private String accessToken(UUID userId) {
        UserEntity user = new UserEntity(
                userId,
                "Test User",
                "test@example.com",
                "password-hash",
                UserRole.CUSTOMER,
                UserStatus.ACTIVE,
                NOW,
                NOW
        );
        return jwtTokenService.generateAccessToken(user);
    }
}
