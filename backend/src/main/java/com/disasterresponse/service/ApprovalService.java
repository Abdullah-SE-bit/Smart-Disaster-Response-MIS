package com.disasterresponse.service;

import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.repository.ApprovalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * UC-22: createApprovalRequest() - insert PENDING approval, notify approver
 * UC-23: reviewRequest()         - APPROVED/REJECTED, execute action if approved, log
 * UC-24: getApprovalHistory()    - paginated, role-filtered history
 */
@Service
@RequiredArgsConstructor
public class ApprovalService {

    private static final Set<String> REQUEST_TYPES = Set.of("RESOURCE_DISPATCH", "TEAM_DEPLOYMENT", "FINANCIAL");
    private static final Set<String> APPROVAL_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED");

    private final ApprovalRepository approvalRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional
    public ApprovalRequest createApprovalRequest(String requestType, Long referenceId, Long requestedBy) {
        String normalizedRequestType = normalizeRequestType(requestType);

        ApprovalRequest savedRequest = approvalRepository.save(ApprovalRequest.builder()
                .requestType(normalizedRequestType)
                .referenceId(referenceId)
                .requestedBy(requestedBy)
                .status("PENDING")
                .requestedAt(LocalDateTime.now())
                .build());

        notificationService.notifyApprover(normalizedRequestType, savedRequest.getRequestId());
        auditService.logAction(requestedBy, "SUBMIT_APPROVAL_REQUEST", "ApprovalRequests", savedRequest.getRequestId());
        return savedRequest;
    }

    @Transactional
    public ApprovalRequest reviewRequest(Long requestId, Long approverId, String decision, String remarks) {
        throw new UnsupportedOperationException("reviewRequest() not yet implemented");
    }

    public List<ApprovalRequest> getApprovalHistory(String status, String requestType, Long userId, String role) {
        String normalizedStatus = normalizeOptionalStatus(status);
        String normalizedRequestType = normalizeOptionalRequestType(requestType);
        boolean privilegedRole = isPrivilegedRole(role);

        return approvalRepository.findAll().stream()
                .filter(request -> normalizedStatus == null || normalizedStatus.equals(request.getStatus()))
                .filter(request -> normalizedRequestType == null || normalizedRequestType.equals(request.getRequestType()))
                .filter(request -> privilegedRole || request.getRequestedBy().equals(userId))
                .sorted(Comparator.comparing(ApprovalRequest::getRequestedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private void executeApprovedAction(String requestType, Long referenceId) {
        throw new UnsupportedOperationException("executeApprovedAction() not yet implemented");
    }

    private String normalizeRequestType(String requestType) {
        if (!StringUtils.hasText(requestType)) {
            throw new IllegalArgumentException("Missing approval request type");
        }

        String normalized = requestType.trim().toUpperCase(Locale.ROOT);
        if (!REQUEST_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid approval request type");
        }

        return normalized;
    }

    private String normalizeOptionalRequestType(String requestType) {
        return StringUtils.hasText(requestType) ? normalizeRequestType(requestType) : null;
    }

    private String normalizeOptionalStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!APPROVAL_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid approval status");
        }

        return normalized;
    }

    private boolean isPrivilegedRole(String role) {
        return "ADMIN".equalsIgnoreCase(role)
                || "WAREHOUSE_MANAGER".equalsIgnoreCase(role)
                || "FINANCE_OFFICER".equalsIgnoreCase(role);
    }
}
