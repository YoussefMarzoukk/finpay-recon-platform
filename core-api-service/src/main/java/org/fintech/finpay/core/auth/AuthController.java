package org.fintech.finpay.core.auth;

import jakarta.validation.Valid;
import org.fintech.finpay.core.auth.dto.AuthenticatedUserResponse;
import org.fintech.finpay.core.auth.dto.LoginRequest;
import org.fintech.finpay.core.auth.dto.LoginResponse;
import org.fintech.finpay.core.auth.dto.RefreshTokenRequest;
import org.fintech.finpay.core.auth.dto.RegisterRequest;
import org.fintech.finpay.core.auth.dto.RegisterResponse;
import org.fintech.finpay.core.user.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public LoginResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @GetMapping("/me")
    public AuthenticatedUserResponse me(@AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        String role = roles == null || roles.isEmpty()
                ? UserRole.CUSTOMER.name()
                : roles.getFirst().replace("ROLE_", "");

        return new AuthenticatedUserResponse(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                UserRole.valueOf(role)
        );
    }
}
