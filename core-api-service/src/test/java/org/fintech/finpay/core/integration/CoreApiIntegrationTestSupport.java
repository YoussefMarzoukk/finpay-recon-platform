package org.fintech.finpay.core.integration;

import org.fintech.finpay.core.account.AccountType;
import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.account.dto.CreateAccountRequest;
import org.fintech.finpay.core.account.dto.DepositRequest;
import org.fintech.finpay.core.auth.dto.LoginRequest;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.auth.dto.RegisterRequest;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.UUID;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
abstract class CoreApiIntegrationTestSupport {

    protected static final String CUSTOMER_PASSWORD = "StrongPassword123!";
    protected static final String ADMIN_EMAIL = "admin@finpay.local";
    protected static final String ADMIN_PASSWORD = "AdminPassword123!";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    protected TestRestTemplate restTemplate;

    protected String adminToken;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.admin.seed.enabled", () -> "true");
        registry.add("app.admin.seed.email", () -> ADMIN_EMAIL);
        registry.add("app.admin.seed.password", () -> ADMIN_PASSWORD);
        registry.add("app.outbox.enabled", () -> "false");
    }

    @BeforeEach
    void setUpAdminToken() {
        adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD).accessToken();
    }

    protected LoginResponse registerAndLoginCustomer() {
        String email = "customer-" + UUID.randomUUID() + "@example.com";
        restTemplate.postForEntity(
                "/api/v1/auth/register",
                new RegisterRequest("Test Customer", email, CUSTOMER_PASSWORD),
                Object.class
        );
        return login(email, CUSTOMER_PASSWORD);
    }

    protected LoginResponse login(String email, String password) {
        ResponseEntity<LoginResponse> response = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(email, password),
                LoginResponse.class
        );
        return response.getBody();
    }

    protected AccountResponse createWallet(String accessToken) {
        ResponseEntity<AccountResponse> response = restTemplate.postForEntity(
                "/api/v1/accounts",
                new HttpEntity<>(new CreateAccountRequest("EUR", AccountType.WALLET), bearer(accessToken)),
                AccountResponse.class
        );
        return response.getBody();
    }

    protected AccountResponse deposit(UUID accountId, String amount) {
        ResponseEntity<AccountResponse> response = restTemplate.postForEntity(
                "/api/v1/accounts/" + accountId + "/deposit",
                new HttpEntity<>(new DepositRequest(new BigDecimal(amount), "EUR", "Initial funding"), bearer(adminToken)),
                AccountResponse.class
        );
        return response.getBody();
    }

    protected ResponseEntity<PaymentResponse> createPayment(
            String accessToken,
            String idempotencyKey,
            CreatePaymentRequest request
    ) {
        HttpHeaders headers = bearer(accessToken);
        headers.add("Idempotency-Key", idempotencyKey);
        return restTemplate.postForEntity(
                "/api/v1/payments",
                new HttpEntity<>(request, headers),
                PaymentResponse.class
        );
    }

    protected AccountResponse getAccount(String accessToken, UUID accountId) {
        return restTemplate.exchange(
                "/api/v1/accounts/" + accountId,
                org.springframework.http.HttpMethod.GET,
                new HttpEntity<>(bearer(accessToken)),
                AccountResponse.class
        ).getBody();
    }

    protected HttpHeaders bearer(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return headers;
    }
}
