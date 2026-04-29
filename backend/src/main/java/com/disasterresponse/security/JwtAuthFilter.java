package com.disasterresponse.security;

import com.disasterresponse.model.User;
import com.disasterresponse.repository.TokenBlacklistRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.service.SecurityAuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT Authentication Filter — UC-30 (Enforce RBAC)
 *
 * Intercepts every HTTP request once, extracts the Bearer JWT from the
 * Authorization header, validates it, and sets the authenticated user
 * in Spring Security's SecurityContext so @PreAuthorize works downstream.
 *
 * Flow:
 *   1. Extract token from "Authorization: Bearer <token>" header
 *   2. Validate signature and expiry via JwtTokenProvider
 *   3. Extract userId and role claims
 *   4. Build UsernamePasswordAuthenticationToken and set in SecurityContext
 *   5. Forward request to the next filter / controller
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final UserRepository userRepository;
    private final SecurityAuditService securityAuditService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String token = extractToken(request);

        if (StringUtils.hasText(token) && !tokenBlacklistRepository.existsByToken(token) && jwtTokenProvider.validateToken(token)) {
            Long userId = jwtTokenProvider.extractUserId(token);
            String role = jwtTokenProvider.extractRole(token);
            User user = userRepository.findById(userId).orElse(null);

            if (user != null && user.isActive() && StringUtils.hasText(role) && role.equals(user.getRole())) {
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
                var auth = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } else {
                SecurityContextHolder.clearContext();
                securityAuditService.logTokenRejected(request.getRequestURI());
            }
        } else if (StringUtils.hasText(token)) {
            SecurityContextHolder.clearContext();
            securityAuditService.logTokenRejected(request.getRequestURI());
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts the raw JWT from the Authorization header.
     * Returns null if the header is missing or not a Bearer token.
     */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
