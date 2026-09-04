package org.fintech.finpay.core.account;

import jakarta.validation.Valid;
import org.fintech.finpay.core.account.dto.AccountResponse;
import org.fintech.finpay.core.account.dto.CreateAccountRequest;
import org.fintech.finpay.core.account.dto.DepositRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateAccountRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(accountService.createAccount(currentUserId(jwt), request));
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccount(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID accountId
    ) {
        return accountService.getAccount(currentUserId(jwt), accountId);
    }

    @PostMapping("/{accountId}/deposit")
    public AccountResponse deposit(
            @PathVariable UUID accountId,
            @Valid @RequestBody DepositRequest request
    ) {
        return accountService.deposit(accountId, request);
    }

    private UUID currentUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
