package org.fintech.finpay.core.payout.external;

public class ExternalPayoutException extends RuntimeException {

    public ExternalPayoutException(String message) {
        super(message);
    }
}
