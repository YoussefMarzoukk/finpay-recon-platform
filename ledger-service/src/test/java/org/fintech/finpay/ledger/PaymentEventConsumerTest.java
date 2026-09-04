package org.fintech.finpay.ledger;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.fintech.finpay.ledger.consumer.PaymentEventConsumer;
import org.fintech.finpay.ledger.service.ConsumerIdempotencyService;
import org.fintech.finpay.ledger.service.LedgerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PaymentEventConsumerTest {

    @Mock
    private ConsumerIdempotencyService consumerIdempotencyService;

    @Mock
    private LedgerService ledgerService;

    @Test
    void malformedPaymentEventThrowsForKafkaErrorHandler() {
        PaymentEventConsumer consumer = new PaymentEventConsumer(
                consumerIdempotencyService,
                ledgerService,
                new ObjectMapper()
        );

        assertThatThrownBy(() -> consumer.onPaymentCompleted("{not-json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Payment event payload is malformed");

        verifyNoInteractions(consumerIdempotencyService, ledgerService);
    }
}
