package org.fintech.finpay.core.payout.external;

public interface ExternalPayoutClient {

    ProviderPayoutResponse createPayout(ProviderPayoutRequest request);
}
