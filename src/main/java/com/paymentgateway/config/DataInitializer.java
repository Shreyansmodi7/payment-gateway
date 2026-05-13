package com.paymentgateway.config;

import com.paymentgateway.model.User;
import com.paymentgateway.model.Wallet;
import com.paymentgateway.repository.UserRepository;
import com.paymentgateway.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    CommandLineRunner seedData() {
        return args -> {

            // ── Admin user ────────────────────────────────────
            if (!userRepository.existsByUsername("admin")) {
                User admin = User.builder()
                        .username("admin")
                        .email("admin@securepay.dev")
                        .password(passwordEncoder.encode("Admin@1234"))
                        .firstName("System")
                        .lastName("Administrator")
                        .role(User.Role.ROLE_ADMIN)
                        .active(true)
                        .verified(true)
                        .build();
                admin = userRepository.save(admin);

                Wallet adminWallet = Wallet.builder()
                        .user(admin)
                        .balance(new BigDecimal("100000.00"))
                        .currency("USD")
                        .build();
                walletRepository.save(adminWallet);
                log.info("✅ Seeded admin user  → username: admin | password: Admin@1234");
            }

            // ── Demo user ─────────────────────────────────────
            if (!userRepository.existsByUsername("demo_user")) {
                User demo = User.builder()
                        .username("demo_user")
                        .email("demo@securepay.dev")
                        .password(passwordEncoder.encode("Demo@1234"))
                        .firstName("Demo")
                        .lastName("User")
                        .role(User.Role.ROLE_USER)
                        .active(true)
                        .verified(true)
                        .build();
                demo = userRepository.save(demo);

                Wallet demoWallet = Wallet.builder()
                        .user(demo)
                        .balance(new BigDecimal("5000.00"))
                        .currency("USD")
                        .build();
                walletRepository.save(demoWallet);
                log.info("✅ Seeded demo user   → username: demo_user | password: Demo@1234");
            }

            log.info("🚀 Payment Gateway started → Swagger UI: http://localhost:8080/swagger-ui.html");
            log.info("🗄️  H2 Console            → http://localhost:8080/h2-console");
        };
    }
}
