package org.fintech.finpay.core.payout.external;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FakeExternalPayoutClient implements ExternalPayoutClient {

    private final boolean forceFailure;
    private final boolean forceTimeout;

    public FakeExternalPayoutClient(
            @Value("${app.payout.fake-provider.force-failure:false}") boolean forceFailure,
            @Value("${app.payout.fake-provider.force-timeout:false}") boolean forceTimeout
    ) {
        this.forceFailure = forceFailure;
        this.forceTimeout = forceTimeout;
    }

    @Override
    public ProviderPayoutResponse createPayout(ProviderPayoutRequest request) {
        if (forceTimeout) {
            throw new ExternalPayoutException("Simulated payout provider timeout");
        }

        if (forceFailure) {
            throw new ExternalPayoutException("Simulated payout provider failure");
        }

        return new ProviderPayoutResponse("BANK-REF-" + request.payoutId().toString().substring(0, 8).toUpperCase());
    }
}
