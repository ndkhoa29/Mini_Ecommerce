package com.example.mini_ecommerce.auth.bootstrap;

import com.example.mini_ecommerce.user.entity.UserRole;
import com.example.mini_ecommerce.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            return;
        }
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (userService.existsByEmail(normalizedEmail)) {
            return;
        }
        String passwordHash = passwordEncoder.encode(adminPassword);
        userService.createUser(normalizedEmail, passwordHash, "Administrator", null, UserRole.ADMIN);
        log.info("Seeded initial ADMIN account: {}", normalizedEmail);
    }
}
