package org.fintech.finpay.core.integration;

import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentIdempotencyIntegrationTest extends CoreApiIntegrationTestSupport {

    @Test
    void duplicatePaymentRequestReturnsStoredResponseAndDebitsOnce() {
        LoginResponse senderLogin = registerAndLoginCustomer();
        LoginResponse recipientLogin = registerAndLoginCustomer();
        AccountResponse sourceAccount = createWallet(senderLogin.accessToken());
        AccountResponse destinationAccount = createWallet(recipientLogin.accessToken());
        deposit(sourceAccount.accountId(), "100.00");

        CreatePaymentRequest originalRequest = new CreatePaymentRequest(
                sourceAccount.accountId(),
                destinationAccount.accountId(),
                new BigDecimal("30.00"),
                "EUR",
                "Idempotent transfer"
        );
        String idempotencyKey = "idempotency-" + UUID.randomUUID();

        ResponseEntity<PaymentResponse> first = createPayment(senderLogin.accessToken(), idempotencyKey, originalRequest);
        ResponseEntity<PaymentResponse> second = createPayment(senderLogin.accessToken(), idempotencyKey, originalRequest);
        ResponseEntity<String> conflict = createPaymentAsString(
                senderLogin.accessToken(),
                idempotencyKey,
                new CreatePaymentRequest(
                        sourceAccount.accountId(),
                        destinationAccount.accountId(),
                        new BigDecimal("35.00"),
                        "EUR",
                        "Conflicting transfer"
                )
        );

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(first.getBody()).isNotNull();
        assertThat(second.getBody()).isNotNull();
        assertThat(second.getBody().paymentId()).isEqualTo(first.getBody().paymentId());

        AccountResponse updatedSource = getAccount(senderLogin.accessToken(), sourceAccount.accountId());
        assertThat(updatedSource.balance()).isEqualByComparingTo("70.00");
    }

    private ResponseEntity<String> createPaymentAsString(
            String accessToken,
            String idempotencyKey,
            CreatePaymentRequest request
    ) {
        HttpHeaders headers = bearer(accessToken);
        headers.add("Idempotency-Key", idempotencyKey);
        return restTemplate.postForEntity(
                "/api/v1/payments",
                new HttpEntity<>(request, headers),
                String.class
        );
    }
}
