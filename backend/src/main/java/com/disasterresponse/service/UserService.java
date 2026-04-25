package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateUserRequest;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * UC-03: Manage user accounts.
 * createUser()             — validate unique username, hash temp password, save, email user
 * getAllUsers()            — list all users (Admin only)
 * deactivateUser()         — set is_active = false
 * validateUniqueUsername() — throws DuplicateUserException if taken
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public User createUser(CreateUserRequest request, Long adminId) {
        // TODO:
        // 1. validateUniqueUsername(request.getUsername())
        // 2. Generate temp password, hash with passwordEncoder.encode()
        // 3. Build and save User entity
        // 4. auditService.logAction(adminId, "CREATE_USER", "Users", newUser.getUserId())
        // 5. sendTempPasswordEmail(email, tempPassword) — simple placeholder for now
        // 6. Return saved user
        throw new UnsupportedOperationException("createUser() not yet implemented");
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public void deactivateUser(Long userId, Long adminId) {
        // TODO: set isActive = false, save, log action
        throw new UnsupportedOperationException("deactivateUser() not yet implemented");
    }

    private void validateUniqueUsername(String username) {
        // TODO: if userRepository.existsByUsername(username) throw DuplicateUserException
        throw new UnsupportedOperationException("validateUniqueUsername() not yet implemented");
    }

    private void sendTempPasswordEmail(String email, String tempPassword) {
        // TODO: integrate email sender (Spring Mail) — placeholder log for now
        System.out.println("TODO: Send temp password to " + email);
    }
}
