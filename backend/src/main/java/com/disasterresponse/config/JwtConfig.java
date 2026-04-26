package com.disasterresponse.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * JWT configuration properties loaded from application.properties.
 * jwt.secret       — signing key (must be ≥256 bits in production)
 * jwt.expiration-ms — token lifetime in milliseconds (default: 8 hours)
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {
    private String secret;
    private long expirationMs;
    private String issuer;
}
