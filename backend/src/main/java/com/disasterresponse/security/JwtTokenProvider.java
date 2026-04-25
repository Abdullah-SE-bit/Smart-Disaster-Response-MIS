package com.disasterresponse.security;

import com.disasterresponse.config.JwtConfig;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

/**
 * JWT Token Provider — UC-30, UC-31
 *
 * Handles all JWT operations:
 *  - generateToken()   : creates a signed JWT with userId and role claims
 *  - validateToken()   : checks signature and expiry
 *  - extractUserId()   : decodes the subject claim (user ID)
 *  - extractRole()     : decodes the "role" custom claim
 *
 * Security: uses HMAC-SHA256; secret key must be at least 256 bits.
 * Tokens expire after jwt.expiration-ms milliseconds (default 8 hours).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtConfig jwtConfig;

    // TODO: Implement generateToken(Long userId, String role) → String
    public String generateToken(Long userId, String role) {
        // Stub — implement JWT generation using jwtConfig.getSecret() and jwtConfig.getExpirationMs()
        throw new UnsupportedOperationException("generateToken() not yet implemented");
    }

    // TODO: Implement validateToken(String token) → boolean
    public boolean validateToken(String token) {
        // Stub — validate signature and check expiry; return false on JwtException
        throw new UnsupportedOperationException("validateToken() not yet implemented");
    }

    // TODO: Implement extractUserId(String token) → Long
    public Long extractUserId(String token) {
        // Stub — parse token and return Long.parseLong(claims.getSubject())
        throw new UnsupportedOperationException("extractUserId() not yet implemented");
    }

    // TODO: Implement extractRole(String token) → String
    public String extractRole(String token) {
        // Stub — parse token and return (String) claims.get("role")
        throw new UnsupportedOperationException("extractRole() not yet implemented");
    }

    private Key getSigningKey() {
        // TODO: return Keys.hmacShaKeyFor(jwtConfig.getSecret().getBytes(StandardCharsets.UTF_8));
        throw new UnsupportedOperationException("getSigningKey() not yet implemented");
    }
}
