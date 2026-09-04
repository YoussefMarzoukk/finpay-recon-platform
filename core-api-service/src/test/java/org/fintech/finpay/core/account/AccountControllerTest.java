package org.fintech.finpay.core.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.account.dto.CreateAccountRequest;
import org.fintech.finpay.core.account.dto.DepositRequest;
import org.fintech.finpay.core.auth.token.JwtTokenService;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import({SecurityConfig.class, ClockConfig.class, GlobalExceptionHandler.class, JwtTokenService.class})
@TestPropertySource(properties = {
        "app.jwt.secret=dev-only-secret-change-before-deployment",
        "app.jwt.access-token-minutes=15"
})
class AccountControllerTest {

    private static final Instant NOW = Instant.parse("2026-08-27T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private AccountService accountService;

    @Test
    void createAccountReturnsCreated() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        CreateAccountRequest request = new CreateAccountRequest("EUR", AccountType.WALLET);

        when(accountService.createAccount(userId, request)).thenReturn(new AccountResponse(
                accountId,
                "FP-2026-000001",
                "EUR",
                new BigDecimal("0.00"),
                new BigDecimal("0.00"),
                AccountStatus.ACTIVE,
                AccountType.WALLET,
                NOW
        ));

        mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + accessToken(userId, UserRole.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.accountNumber").value("FP-2026-000001"))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.balance").value(0.00))
                .andExpect(jsonPath("$.availableBalance").value(0.00))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("WALLET"));
    }

    @Test
    void customerCannotDeposit() throws Exception {
        UUID accountId = UUID.randomUUID();
        DepositRequest request = new DepositRequest(new BigDecimal("50.00"), "EUR", "Funding");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", accountId)
                        .header("Authorization", "Bearer " + accessToken(UUID.randomUUID(), UserRole.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(accountService);
    }

    @Test
    void adminCanDeposit() throws Exception {
        UUID accountId = UUID.randomUUID();
        DepositRequest request = new DepositRequest(new BigDecimal("50.00"), "EUR", "Funding");

        when(accountService.deposit(accountId, request)).thenReturn(new AccountResponse(
                accountId,
                "FP-2026-000001",
                "EUR",
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                AccountStatus.ACTIVE,
                AccountType.WALLET,
                NOW
        ));

        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", accountId)
                        .header("Authorization", "Bearer " + accessToken(UUID.randomUUID(), UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.balance").value(50.00))
                .andExpect(jsonPath("$.availableBalance").value(50.00));
    }

    private String accessToken(UUID userId, UserRole role) {
        UserEntity user = new UserEntity(
                userId,
                "Test User",
                "test@example.com",
                "password-hash",
                role,
                UserStatus.ACTIVE,
                NOW,
                NOW
        );
        return jwtTokenService.generateAccessToken(user);
    }
}
