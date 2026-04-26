package com.disasterresponse.service;

import com.disasterresponse.config.BootstrapAdminProperties;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.util.PasswordPolicyUtil;
import com.disasterresponse.util.RoleConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the first admin account so UC-01 and UC-03 are usable on a fresh database.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapAdminInitializer implements CommandLineRunner {

    private final BootstrapAdminProperties bootstrapAdminProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    @Transactional
    public void run(String... args) {
        String username = bootstrapAdminProperties.getUsername();
        if (username == null || username.isBlank()) {
            return;
        }

        if (userRepository.existsByUsernameIgnoreCase(username.trim())) {
            return;
        }

        String password = bootstrapAdminProperties.getPassword();
        if (!PasswordPolicyUtil.isValid(password)) {
            throw new IllegalStateException("Bootstrap admin password is too weak. " + PasswordPolicyUtil.getPolicyDescription());
        }

        User admin = userRepository.save(User.builder()
                .username(username.trim())
                .passwordHash(passwordEncoder.encode(password))
                .role(RoleConstants.ADMIN)
                .fullName(bootstrapAdminProperties.getFullName())
                .email(bootstrapAdminProperties.getEmail())
                .isActive(true)
                .build());

        auditService.logAction(admin.getUserId(), "BOOTSTRAP_ADMIN_CREATED", "Users", admin.getUserId());
        log.info("Seeded bootstrap admin account '{}'.", admin.getUsername());
    }
}
