package org.fintech.finpay.core.internal;

import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.internal.dto.SettlementCandidateResponse;
import org.fintech.finpay.core.payment.PaymentEntity;
import org.fintech.finpay.core.payment.PaymentRepository;
import org.fintech.finpay.core.payment.PaymentStatus;
import org.fintech.finpay.core.payout.PayoutEntity;
import org.fintech.finpay.core.payout.PayoutRepository;
import org.fintech.finpay.core.payout.PayoutStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/internal/api/v1/transactions")
public class InternalTransactionController {

    private final PaymentRepository paymentRepository;
    private final PayoutRepository payoutRepository;
    private final String internalApiKey;

    public InternalTransactionController(
            PaymentRepository paymentRepository,
            PayoutRepository payoutRepository,
            @Value("${app.internal.api-key}") String internalApiKey
    ) {
        this.paymentRepository = paymentRepository;
        this.payoutRepository = payoutRepository;
        this.internalApiKey = internalApiKey;
    }

    @GetMapping("/settlement-candidates")
    public List<SettlementCandidateResponse> settlementCandidates(
            @RequestHeader(value = "X-Internal-Api-Key", required = false) String providedApiKey,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        requireInternalApiKey(providedApiKey);

        List<SettlementCandidateResponse> candidates = new ArrayList<>();
        candidates.addAll(paymentRepository.findByStatusAndCompletedAtBetween(PaymentStatus.COMPLETED, from, to)
                .stream()
                .map(this::paymentCandidate)
                .toList());
        candidates.addAll(payoutRepository.findByStatusAndCompletedAtBetween(PayoutStatus.COMPLETED, from, to)
                .stream()
                .map(this::payoutCandidate)
                .toList());

        return candidates.stream()
                .sorted(Comparator.comparing(SettlementCandidateResponse::completedAt))
                .toList();
    }

    private void requireInternalApiKey(String providedApiKey) {
        if (!internalApiKey.equals(providedApiKey)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_INTERNAL_API_KEY", "Internal API key is invalid");
        }
    }

    private SettlementCandidateResponse paymentCandidate(PaymentEntity payment) {
        return new SettlementCandidateResponse(
                payment.getId(),
                payment.getId().toString(),
                "PAYMENT",
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus().name(),
                payment.getCompletedAt()
        );
    }

    private SettlementCandidateResponse payoutCandidate(PayoutEntity payout) {
        return new SettlementCandidateResponse(
                payout.getId(),
                payout.getProviderReference(),
                "PAYOUT",
                payout.getAmount(),
                payout.getCurrency(),
                payout.getStatus().name(),
                payout.getCompletedAt()
        );
    }
}
