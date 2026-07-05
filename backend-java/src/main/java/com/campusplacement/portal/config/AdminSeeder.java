package com.campusplacement.portal.config;

import com.campusplacement.portal.entity.Role;
import com.campusplacement.portal.entity.User;
import com.campusplacement.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Idempotent seeder that ensures a default admin exists so users can log in on first boot.
 * Change credentials in production. See /app/memory/test_credentials.md
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        String email = "admin@campus.edu";
        if (userRepo.findByEmailIgnoreCase(email).isEmpty()) {
            userRepo.save(User.builder()
                    .fullName("Placement Officer")
                    .email(email)
                    .passwordHash(encoder.encode("Admin@123"))
                    .role(Role.ADMIN)
                    .active(true)
                    .build());
            log.info("Seeded default admin: {}", email);
        }
    }
}
