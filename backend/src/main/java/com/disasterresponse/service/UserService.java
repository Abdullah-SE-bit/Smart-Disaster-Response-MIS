package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateUserRequest;
import com.disasterresponse.dto.request.UpdateUserRequest;
import com.disasterresponse.dto.response.CreateUserResponse;
import com.disasterresponse.dto.response.UserResponse;
import com.disasterresponse.exception.DuplicateUserException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.util.PasswordPolicyUtil;
import com.disasterresponse.util.RoleConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * UC-03 administrative user management.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*?";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public CreateUserResponse createUser(CreateUserRequest request, Long adminId) {
        validateUniqueUsername(request.getUsername());
        validateUniqueEmail(request.getEmail());

        String role = normalizeAndValidateRole(request.getRole());
        String temporaryPassword = resolveTemporaryPassword(request);
        String passwordHash = passwordEncoder.encode(temporaryPassword);

        try {
            User savedUser = userRepository.save(User.builder()
                    .username(request.getUsername().trim())
                    .passwordHash(passwordHash)
                    .role(role)
                    .fullName(request.getFullName().trim())
                    .email(request.getEmail().trim())
                    .isActive(true)
                    .build());

            NotificationService.NotificationResult notificationResult =
                    notificationService.notifyTemporaryPassword(savedUser.getEmail(), savedUser.getUsername(), temporaryPassword);
            auditService.logAction(adminId, "CREATE_USER", "Users", savedUser.getUserId());

            return toCreateResponse(savedUser, notificationResult);
        } finally {
            request.setTemporaryPassword(null);
            temporaryPassword = null;
        }
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request, Long adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        validateUniqueUsername(request.getUsername(), userId);
        validateUniqueEmail(request.getEmail(), userId);

        user.setUsername(request.getUsername().trim());
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail().trim());
        user.setRole(normalizeAndValidateRole(request.getRole()));

        User updatedUser = userRepository.save(user);
        auditService.logAction(adminId, "UPDATE_USER", "Users", updatedUser.getUserId());
        return toResponse(updatedUser);
    }

    @Transactional
    public void deactivateUser(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new IllegalArgumentException("You cannot deactivate your own account");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setActive(false);
        userRepository.save(user);
        auditService.logAction(adminId, "DEACTIVATE_USER", "Users", userId);
    }

    private void validateUniqueUsername(String username) {
        if (userRepository.existsByUsernameIgnoreCase(username.trim())) {
            throw new DuplicateUserException("Username is already in use");
        }
    }

    private void validateUniqueUsername(String username, Long userId) {
        if (userRepository.existsByUsernameIgnoreCaseAndUserIdNot(username.trim(), userId)) {
            throw new DuplicateUserException("Username is already in use");
        }
    }

    private void validateUniqueEmail(String email) {
        if (userRepository.existsByEmailIgnoreCase(email.trim())) {
            throw new DuplicateUserException("Email is already in use");
        }
    }

    private void validateUniqueEmail(String email, Long userId) {
        if (userRepository.existsByEmailIgnoreCaseAndUserIdNot(email.trim(), userId)) {
            throw new DuplicateUserException("Email is already in use");
        }
    }

    private String normalizeAndValidateRole(String role) {
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        if (!RoleConstants.isValid(normalizedRole)) {
            throw new IllegalArgumentException("Invalid role");
        }
        return normalizedRole;
    }

    private String generateTemporaryPassword() {
        while (true) {
            StringBuilder password = new StringBuilder();
            while (password.length() < 14) {
                int index = secureRandom.nextInt(TEMP_PASSWORD_CHARS.length());
                password.append(TEMP_PASSWORD_CHARS.charAt(index));
            }

            String generated = password.toString();
            if (PasswordPolicyUtil.isValid(generated)) {
                return generated;
            }
        }
    }

    private String resolveTemporaryPassword(CreateUserRequest request) {
        if (!StringUtils.hasText(request.getTemporaryPassword())) {
            return generateTemporaryPassword();
        }

        String temporaryPassword = request.getTemporaryPassword();
        if (!PasswordPolicyUtil.isValid(temporaryPassword)) {
            throw new IllegalArgumentException("Temporary password is too weak. " + PasswordPolicyUtil.getPolicyDescription());
        }

        return temporaryPassword;
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private CreateUserResponse toCreateResponse(User user, NotificationService.NotificationResult notificationResult) {
        return CreateUserResponse.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .welcomeEmailSent(notificationResult.delivered())
                .onboardingMessage(notificationResult.onboardingMessage())
                .build();
    }
}
