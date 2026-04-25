package com.disasterresponse.service;

import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.repository.ApprovalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * UC-22: createApprovalRequest() — insert PENDING approval, notify approver
 * UC-23: reviewRequest()         — APPROVED/REJECTED, execute action if approved, log
 * UC-24: getApprovalHistory()    — paginated, role-filtered history
 */
@Service
@RequiredArgsConstructor
public class ApprovalService {

    private final ApprovalRepository approvalRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional
    public ApprovalRequest createApprovalRequest(String requestType, Long referenceId, Long requestedBy) {
        // TODO:
        // 1. Insert ApprovalRequest (status=PENDING)
        // 2. notificationService.notifyApprover(requestType, requestId)
        // 3. auditService.logAction(requestedBy, "SUBMIT_APPROVAL_REQUEST", ...)
        throw new UnsupportedOperationException("createApprovalRequest() not yet implemented");
    }

    @Transactional
    public ApprovalRequest reviewRequest(Long requestId, Long approverId, String decision, String remarks) {
        // TODO:
        // 1. Fetch request, validate status == PENDING
        // 2. Validate approverId != requestedBy
        // 3. Update: status, reviewedBy, reviewedAt, remarks
        // 4. If APPROVED: executeApprovedAction(requestType, referenceId)
        // 5. notificationService.notifyRequester(requestedBy, decision)
        // 6. Log action
        throw new UnsupportedOperationException("reviewRequest() not yet implemented");
    }

    public List<ApprovalRequest> getApprovalHistory(String status, String requestType, Long userId, String role) {
        // TODO: role-based filter — Admins see all; Operators see own
        throw new UnsupportedOperationException("getApprovalHistory() not yet implemented");
    }

    private void executeApprovedAction(String requestType, Long referenceId) {
        // TODO: route to correct service based on requestType
        // RESOURCE_DISPATCH → resourceService.dispatchResources()
        // TEAM_DEPLOYMENT   → teamService.activateAssignment()
        // FINANCIAL         → financeService.approveTransaction()
        throw new UnsupportedOperationException("executeApprovedAction() not yet implemented");
    }
}
