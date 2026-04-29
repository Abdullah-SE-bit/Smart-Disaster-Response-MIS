package com.disasterresponse.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Utility to retrieve the currently authenticated user's ID
 * from the Spring SecurityContext — used by services to identify
 * which user is performing an action (for AuditLog, etc.).
 */
@Component
public class SecurityContextHelper {

    /**
     * Returns the user ID of the currently authenticated user.
     * The JwtAuthFilter sets the principal as the userId (Long).
     *
     * @return Long userId
     * @throws IllegalStateException if no authentication is present
     */
    public Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Long)) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }
        return (Long) auth.getPrincipal();
    }

    /**
     * Returns the role of the currently authenticated user.
     * e.g., "ADMIN", "OPERATOR", "WAREHOUSE_MANAGER"
     */
    public String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse(null);
    }
}
