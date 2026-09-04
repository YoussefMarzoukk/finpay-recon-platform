package org.fintech.finpay.core.integration;

import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.payment.PaymentStatus;
import org.fintech.finpay.core.payment.dto.CreatePaymentRequest;
import org.fintech.finpay.core.payment.dto.PaymentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentConcurrencyIntegrationTest extends CoreApiIntegrationTestSupport {

    @Test
    void concurrentPaymentsCannotOverdrawSourceAccount() throws Exception {
        LoginResponse senderLogin = registerAndLoginCustomer();
        LoginResponse recipientOneLogin = registerAndLoginCustomer();
        LoginResponse recipientTwoLogin = registerAndLoginCustomer();
        AccountResponse sourceAccount = createWallet(senderLogin.accessToken());
        AccountResponse destinationOne = createWallet(recipientOneLogin.accessToken());
        AccountResponse destinationTwo = createWallet(recipientTwoLogin.accessToken());
        deposit(sourceAccount.accountId(), "100.00");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Callable<ResponseEntity<PaymentResponse>>> calls = List.of(
                    () -> createPayment(senderLogin.accessToken(), "concurrency-a-" + UUID.randomUUID(), paymentRequest(sourceAccount, destinationOne)),
                    () -> createPayment(senderLogin.accessToken(), "concurrency-b-" + UUID.randomUUID(), paymentRequest(sourceAccount, destinationTwo))
            );

            List<PaymentResponse> responses = executor.invokeAll(calls)
                    .stream()
                    .map(future -> {
                        try {
                            return future.get().getBody();
                        } catch (Exception exception) {
                            throw new IllegalStateException(exception);
                        }
                    })
                    .toList();

            assertThat(responses)
                    .extracting(PaymentResponse::status)
                    .containsExactlyInAnyOrder(PaymentStatus.COMPLETED, PaymentStatus.FAILED);

            AccountResponse updatedSource = getAccount(senderLogin.accessToken(), sourceAccount.accountId());
            assertThat(updatedSource.balance()).isEqualByComparingTo("20.00");
            assertThat(updatedSource.availableBalance()).isEqualByComparingTo("20.00");
        } finally {
            executor.shutdownNow();
        }
    }

    private CreatePaymentRequest paymentRequest(AccountResponse sourceAccount, AccountResponse destinationAccount) {
        return new CreatePaymentRequest(
                sourceAccount.accountId(),
                destinationAccount.accountId(),
                new BigDecimal("80.00"),
                "EUR",
                "Concurrent transfer"
        );
    }
}
