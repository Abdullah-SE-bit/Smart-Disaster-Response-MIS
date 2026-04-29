package com.disasterresponse.service;

import com.disasterresponse.model.AuditLog;
import com.disasterresponse.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * UC-28: getAuditLogs() — paginated, filtered audit trail (read-only)
 * logAction()           — called by all services to write audit entries
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Writes a new audit log entry. Called from every service on critical actions.
     * Note: DB triggers also write to AuditLog for financial transactions (UC-18 to UC-20).
     */
    public void logAction(Long userId, String action, String tableAffected, Long recordId) {
        AuditLog log = AuditLog.builder()
                .userId(userId)
                .action(action)
                .tableAffected(tableAffected)
                .recordId(recordId)
                .build(); // timestamp set by @PrePersist
        auditLogRepository.save(log);
    }

    /**
     * UC-28: Retrieve paginated, filtered audit logs (Admin only).
     */
    public Page<AuditLog> getAuditLogs(Long userId, String action,
                                        LocalDateTime from, LocalDateTime to,
                                        Pageable pageable) {
        String normalizedAction = (action == null || action.isBlank()) ? null : action.trim();
        return auditLogRepository.findByFilters(userId, normalizedAction, from, to, pageable);
    }
}
