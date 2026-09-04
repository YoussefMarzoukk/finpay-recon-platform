package org.fintech.finpay.core.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Component
public class AdminUserSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final boolean enabled;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminUserSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${app.admin.seed.enabled:false}") boolean enabled,
            @Value("${app.admin.seed.email:admin@finpay.local}") String email,
            @Value("${app.admin.seed.password:AdminPassword123!}") String password,
            @Value("${app.admin.seed.full-name:FinPay Admin}") String fullName
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.enabled = enabled;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        Instant now = Instant.now(clock);
        userRepository.save(new UserEntity(
                UUID.randomUUID(),
                fullName.trim(),
                normalizedEmail,
                passwordEncoder.encode(password),
                UserRole.ADMIN,
                UserStatus.ACTIVE,
                now,
                now
        ));
    }
}
