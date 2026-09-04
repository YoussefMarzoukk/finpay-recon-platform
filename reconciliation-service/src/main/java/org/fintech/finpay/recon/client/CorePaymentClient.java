package org.fintech.finpay.recon.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Component
public class CorePaymentClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public CorePaymentClient(
            RestClient.Builder restClientBuilder,
            @Value("${core-api.base-url}") String coreApiBaseUrl,
            @Value("${app.internal.api-key}") String internalApiKey
    ) {
        this.restClient = restClientBuilder.baseUrl(coreApiBaseUrl).build();
        this.internalApiKey = internalApiKey;
    }

    public List<CoreSettlementCandidate> settlementCandidates(Instant from, Instant to) {
        CoreSettlementCandidate[] response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/api/v1/transactions/settlement-candidates")
                        .queryParam("from", from)
                        .queryParam("to", to)
                        .build())
                .header("X-Internal-Api-Key", internalApiKey)
                .retrieve()
                .body(CoreSettlementCandidate[].class);

        return response == null ? List.of() : Arrays.asList(response);
    }
}
