package org.fintech.finpay.core.integration;

import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.payment.PaymentStatus;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentFlowIntegrationTest extends CoreApiIntegrationTestSupport {

    @Test
    void paymentFlowRegistersUsersMovesMoneyAndUpdatesBalances() {
        LoginResponse senderLogin = registerAndLoginCustomer();
        LoginResponse recipientLogin = registerAndLoginCustomer();
        AccountResponse sourceAccount = createWallet(senderLogin.accessToken());
        AccountResponse destinationAccount = createWallet(recipientLogin.accessToken());

        deposit(sourceAccount.accountId(), "100.00");

        ResponseEntity<PaymentResponse> paymentResponse = createPayment(
                senderLogin.accessToken(),
                "flow-" + java.util.UUID.randomUUID(),
                new CreatePaymentRequest(
                        sourceAccount.accountId(),
                        destinationAccount.accountId(),
                        new BigDecimal("40.00"),
                        "EUR",
                        "Integration transfer"
                )
        );

        assertThat(paymentResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(paymentResponse.getBody()).isNotNull();
        assertThat(paymentResponse.getBody().status()).isEqualTo(PaymentStatus.COMPLETED);

        AccountResponse updatedSource = getAccount(senderLogin.accessToken(), sourceAccount.accountId());
        AccountResponse updatedDestination = getAccount(recipientLogin.accessToken(), destinationAccount.accountId());

        assertThat(updatedSource.balance()).isEqualByComparingTo("60.00");
        assertThat(updatedSource.availableBalance()).isEqualByComparingTo("60.00");
        assertThat(updatedDestination.balance()).isEqualByComparingTo("40.00");
        assertThat(updatedDestination.availableBalance()).isEqualByComparingTo("40.00");
    }
}
