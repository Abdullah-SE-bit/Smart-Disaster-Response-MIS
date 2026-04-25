package com.disasterresponse.service;

import com.disasterresponse.dto.request.LoginRequest;
import com.disasterresponse.dto.response.AuthResponse;
import com.disasterresponse.exception.AuthenticationException;
import com.disasterresponse.model.TokenBlacklist;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.TokenBlacklistRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * UC-01: authenticate() — validate credentials, generate JWT, log action
 * UC-02: logout()       — blacklist token, log action
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final AuditService auditService;

    /**
     * UC-01: Authenticate user with username and password.
     * Returns a JWT token + role on success.
     * Throws AuthenticationException on invalid credentials or inactive account.
     */
    public AuthResponse authenticate(LoginRequest request) {
        // TODO:
        // 1. Find user by username — throw AuthenticationException if not found
        // 2. Verify passwordEncoder.matches(request.getPassword(), user.getPasswordHash())
        // 3. Check user.isActive() — throw if false
        // 4. Generate JWT: jwtTokenProvider.generateToken(userId, role)
        // 5. Log: auditService.logAction(userId, "LOGIN_SUCCESS", "Users", userId)
        // 6. Return new AuthResponse(token, role, fullName, userId)
        throw new UnsupportedOperationException("authenticate() not yet implemented");
    }

    /**
     * UC-02: Logout — blacklist the JWT so it cannot be reused.
     */
    public void logout(String token) {
        // TODO:
        // 1. Extract userId from token
        // 2. Save token to TokenBlacklist
        // 3. Log: auditService.logAction(userId, "LOGOUT", "Users", userId)
        throw new UnsupportedOperationException("logout() not yet implemented");
    }
}
