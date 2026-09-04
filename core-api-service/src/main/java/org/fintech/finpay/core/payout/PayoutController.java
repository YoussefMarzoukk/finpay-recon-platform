package org.fintech.finpay.core.payout;

import jakarta.validation.Valid;
import org.fintech.finpay.core.idempotency.IdempotentResponse;
import org.fintech.finpay.core.payout.dto.CreatePayoutRequest;
import org.fintech.finpay.core.payout.dto.PayoutResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payouts")
public class PayoutController {

    private final PayoutService payoutService;

    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @PostMapping
    public ResponseEntity<PayoutResponse> createPayout(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreatePayoutRequest request
    ) {
        IdempotentResponse<PayoutResponse> response = payoutService.createPayout(
                currentUserId(jwt),
                idempotencyKey,
                request
        );

        return ResponseEntity
                .status(response.httpStatus())
                .body(response.body());
    }

    @GetMapping("/{payoutId}")
    public PayoutResponse getPayout(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID payoutId
    ) {
        return payoutService.getPayout(currentUserId(jwt), payoutId);
    }

    private UUID currentUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
