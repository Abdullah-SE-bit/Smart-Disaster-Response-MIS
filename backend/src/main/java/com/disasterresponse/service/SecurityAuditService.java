package com.disasterresponse.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centralized audit logging for security-sensitive events.
 */
@Service
public class SecurityAuditService {

    private final AuditService auditService;

    public SecurityAuditService(AuditService auditService) {
        this.auditService = auditService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logLoginFailure(Long userId) {
        auditService.logAction(userId, "LOGIN_FAILURE", "Users", userId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logInactiveAccountAttempt(Long userId) {
        auditService.logAction(userId, "LOGIN_BLOCKED_INACTIVE", "Users", userId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logTokenRejected(String requestUri) {
        auditService.logAction(null, "TOKEN_REJECTED", normalizePath(requestUri), null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAccessDenied(Long userId, String requestUri) {
        auditService.logAction(userId, "ACCESS_DENIED", normalizePath(requestUri), null);
    }

    private String normalizePath(String requestUri) {
        if (requestUri == null || requestUri.isBlank()) {
            return "UNKNOWN_RESOURCE";
        }
        return requestUri;
    }
}
