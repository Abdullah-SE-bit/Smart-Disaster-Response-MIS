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
import org.springframework.transaction.annotation.Transactional;

/**
 * UC-01 and UC-02 authentication flow.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final AuditService auditService;
    private final SecurityAuditService securityAuditService;

    @Transactional(readOnly = true)
    public AuthResponse authenticate(LoginRequest request) {
        String username = request.getUsername().trim();
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElse(null);

        if (user == null) {
            securityAuditService.logLoginFailure(null);
            throw new AuthenticationException("Invalid username or password");
        }

        if (!user.isActive()) {
            securityAuditService.logInactiveAccountAttempt(user.getUserId());
            throw new AuthenticationException("This account has been deactivated");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            securityAuditService.logLoginFailure(user.getUserId());
            throw new AuthenticationException("Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(user.getUserId(), user.getRole());
        auditService.logAction(user.getUserId(), "LOGIN_SUCCESS", "Users", user.getUserId());

        return new AuthResponse(token, user.getRole(), user.getFullName(), user.getUserId());
    }

    @Transactional
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthenticationException("Missing token");
        }

        if (!jwtTokenProvider.validateToken(token)) {
            throw new AuthenticationException("Invalid token");
        }

        Long userId = jwtTokenProvider.extractUserId(token);

        if (!tokenBlacklistRepository.existsByToken(token)) {
            tokenBlacklistRepository.save(TokenBlacklist.builder().token(token).build());
        }

        auditService.logAction(userId, "LOGOUT", "Users", userId);
    }
}
