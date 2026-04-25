package com.disasterresponse.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Standalone BCrypt utility — cost factor 12 as required by UC-31.
 * In Spring-managed code, prefer injecting PasswordEncoder bean from SecurityConfig.
 * This utility is for non-bean contexts (e.g., database seed scripts).
 */
public final class PasswordEncoderUtil {
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(12);

    public static String encode(String raw) { return ENCODER.encode(raw); }
    public static boolean matches(String raw, String hash) { return ENCODER.matches(raw, hash); }

    private PasswordEncoderUtil() {}
}
