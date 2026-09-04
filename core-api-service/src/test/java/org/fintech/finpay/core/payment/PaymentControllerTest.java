package org.fintech.finpay.core.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.auth.token.JwtTokenService;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.GlobalExceptionHandler;
import org.fintech.finpay.core.config.ClockConfig;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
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
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class, JwtTokenService.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment",
        "app.jwt.access-token-minutes=15"
})
class PaymentControllerTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");
    private static final String IDEMPOTENCY_KEY = "7cdb8a1f-35b1-4f1d-9ad3-1d328e447db1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void createPaymentReturnsIdempotentStatus() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CreatePaymentRequest request = paymentRequest();

        when(paymentService.createPayment(userId, IDEMPOTENCY_KEY, request)).thenReturn(new IdempotentResponse<>(
                paymentResponse(paymentId, request, PaymentStatus.COMPLETED),
                HttpStatus.CREATED
        ));

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .header("Idempotency-Key", IDEMPOTENCY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId").value(paymentId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(10.00))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.completedAt").value(NOW.toString()));
    }

    @Test
    void createPaymentWithoutIdempotencyKeyReturnsBadRequest() throws Exception {
        UUID userId = UUID.randomUUID();
        CreatePaymentRequest request = paymentRequest();

        when(paymentService.createPayment(eq(userId), isNull(), eq(request)))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required"));

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_IDEMPOTENCY_KEY"));
    }

    @Test
    void getPaymentReturnsPayment() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CreatePaymentRequest request = paymentRequest();

        when(paymentService.getPayment(userId, paymentId)).thenReturn(paymentResponse(
                paymentId,
                request,
                PaymentStatus.COMPLETED
        ));

        mockMvc.perform(get("/api/v1/payments/{paymentId}", paymentId)
                        .header("Authorization", "Bearer " + accessToken(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(paymentId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void searchPaymentsAcceptsBlueprintDateFilters() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CreatePaymentRequest request = paymentRequest();

        when(paymentService.searchPayments(
                userId,
                accountId,
                PaymentStatus.COMPLETED,
                Instant.parse("2026-06-01T00:00:00Z"),
                Instant.parse("2026-06-07T00:00:00Z")
        )).thenReturn(List.of(paymentResponse(paymentId, request, PaymentStatus.COMPLETED)));

        mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .param("accountId", accountId.toString())
                        .param("status", "COMPLETED")
                        .param("from", "2026-06-01")
                        .param("to", "2026-06-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].paymentId").value(paymentId.toString()))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    @Test
    void searchPaymentsRejectsInvalidDateRange() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", "Bearer " + accessToken(userId))
                        .param("from", "2026-06-07")
                        .param("to", "2026-06-06"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }

    private CreatePaymentRequest paymentRequest() {
        return new CreatePaymentRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "EUR",
                "Transfer"
        );
    }

    private PaymentResponse paymentResponse(UUID paymentId, CreatePaymentRequest request, PaymentStatus status) {
        return new PaymentResponse(
                paymentId,
                status,
                request.sourceAccountId(),
                request.destinationAccountId(),
                request.amount(),
                request.currency(),
                null,
                null,
                NOW,
                NOW,
                null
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
