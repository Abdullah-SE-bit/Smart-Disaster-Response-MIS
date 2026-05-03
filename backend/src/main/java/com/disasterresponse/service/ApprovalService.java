package com.disasterresponse.service;

import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.model.RescueTeam;
import com.disasterresponse.model.TeamAssignment;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.TeamAssignmentRepository;
import com.disasterresponse.repository.TeamRepository;
import com.disasterresponse.exception.AuthorizationException;
import com.disasterresponse.exception.InsufficientStockException;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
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
    private static final Set<String> RESOURCE_REVIEW_ROLES = Set.of("WAREHOUSE_MANAGER", "ADMIN");

    private final ApprovalRepository approvalRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final ResourceAllocationRepository resourceAllocationRepository;
    private final ResourceRepository resourceRepository;
    private final TeamAssignmentRepository teamAssignmentRepository;
    private final TeamRepository teamRepository;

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
    public ApprovalRequest reviewRequest(Long requestId,
                                         Long approverId,
                                         String approverRole,
                                         String decision,
                                         String remarks) {
        String normalizedDecision = normalizeDecision(decision);
        String normalizedRemarks = StringUtils.hasText(remarks) ? remarks.trim() : null;

        if ("REJECTED".equals(normalizedDecision) && !StringUtils.hasText(normalizedRemarks)) {
            throw new IllegalArgumentException("Remarks are required when rejecting an approval request");
        }

        ApprovalRequest request = approvalRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));

        validateApproverRole(request.getRequestType(), approverRole);

        if (request.getRequestedBy().equals(approverId)) {
            throw new AuthorizationException("You cannot review your own approval request");
        }

        if (!"PENDING".equals(request.getStatus())) {
            throw new InvalidTransitionException("Approval request has already been reviewed");
        }

        if ("APPROVED".equals(normalizedDecision)) {
            executeApprovedAction(request, approverId);
        } else {
            executeRejectedAction(request);
        }

        request.setStatus(normalizedDecision);
        request.setReviewedBy(approverId);
        request.setReviewedAt(LocalDateTime.now());
        request.setRemarks(normalizedRemarks);

        ApprovalRequest reviewedRequest = approvalRepository.save(request);
        auditService.logAction(
                approverId,
                "APPROVED".equals(normalizedDecision) ? "APPROVE_REQUEST" : "REJECT_REQUEST",
                "ApprovalRequests",
                requestId
        );
        notificationService.notifyRequester(request.getRequestedBy(), normalizedDecision);
        return reviewedRequest;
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

    private void executeApprovedAction(ApprovalRequest request, Long approverId) {
        switch (request.getRequestType()) {
            case "RESOURCE_DISPATCH" -> approveResourceDispatch(request, approverId);
            case "TEAM_DEPLOYMENT" -> approveTeamDeployment(request, approverId);
            default -> throw new UnsupportedOperationException(
                    "Approval execution for request type " + request.getRequestType() + " is not yet implemented"
            );
        }
    }

    private void executeRejectedAction(ApprovalRequest request) {
        switch (request.getRequestType()) {
            case "RESOURCE_DISPATCH" -> rejectResourceDispatch(request);
            case "TEAM_DEPLOYMENT" -> rejectTeamDeployment(request);
            default -> {
                // Other workflows can become rejectable once their execution path exists.
            }
        }
    }

    private void approveResourceDispatch(ApprovalRequest request, Long approverId) {
        ResourceAllocation allocation = resourceAllocationRepository.findByIdForUpdate(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource allocation not found"));

        if (!"PENDING".equals(allocation.getStatus())) {
            throw new InvalidTransitionException("Resource allocation is no longer pending review");
        }

        Resource resource = resourceRepository.findById(allocation.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));

        if (allocation.getQuantityDispatched() > resource.getQuantity()) {
            throw new InsufficientStockException("Requested quantity is no longer available in stock");
        }

        allocation.setStatus("APPROVED");
        allocation.setApprovedBy(approverId);
        resourceAllocationRepository.save(allocation);
        auditService.logAction(approverId, "APPROVE_ALLOCATION", "ApprovalRequests", request.getRequestId());
    }

    private void rejectResourceDispatch(ApprovalRequest request) {
        ResourceAllocation allocation = resourceAllocationRepository.findByIdForUpdate(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource allocation not found"));

        if (!"PENDING".equals(allocation.getStatus())) {
            throw new InvalidTransitionException("Resource allocation is no longer pending review");
        }

        allocation.setStatus("REJECTED");
        resourceAllocationRepository.save(allocation);
    }

    private void approveTeamDeployment(ApprovalRequest request, Long approverId) {
        TeamAssignment assignment = teamAssignmentRepository.findByIdForUpdate(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Team assignment request not found"));
        RescueTeam team = teamRepository.findByIdForUpdate(assignment.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Rescue team not found"));

        if (StringUtils.hasText(assignment.getStatus())) {
            throw new InvalidTransitionException("Team assignment request has already been actioned");
        }

        if (!"AVAILABLE".equals(team.getStatus())) {
            throw new InvalidTransitionException("Selected team is no longer available for deployment");
        }

        teamAssignmentRepository.findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(team.getTeamId(), Set.of("ASSIGNED", "BUSY"))
                .ifPresent(existing -> {
                    throw new InvalidTransitionException("Selected team already has an active assignment");
                });

        assignment.setStatus("ASSIGNED");
        assignment.setAssignedAt(LocalDateTime.now());
        teamAssignmentRepository.save(assignment);
        auditService.logAction(approverId, "ASSIGN_TEAM", "TeamAssignments", assignment.getAssignmentId());
    }

    private void rejectTeamDeployment(ApprovalRequest request) {
        TeamAssignment assignment = teamAssignmentRepository.findByIdForUpdate(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Team assignment request not found"));

        if (StringUtils.hasText(assignment.getStatus())) {
            throw new InvalidTransitionException("Team assignment request has already been actioned");
        }

        teamAssignmentRepository.delete(assignment);
    }

    private void validateApproverRole(String requestType, String approverRole) {
        if (!StringUtils.hasText(approverRole)) {
            throw new AuthorizationException("Missing approver role");
        }

        String normalizedRole = approverRole.trim().toUpperCase(Locale.ROOT);
        boolean authorized = switch (requestType) {
            case "RESOURCE_DISPATCH" -> RESOURCE_REVIEW_ROLES.contains(normalizedRole);
            case "TEAM_DEPLOYMENT", "FINANCIAL" -> "ADMIN".equals(normalizedRole);
            default -> false;
        };

        if (!authorized) {
            throw new AuthorizationException("You are not allowed to review this approval request");
        }
    }

    private String normalizeDecision(String decision) {
        if (!StringUtils.hasText(decision)) {
            throw new IllegalArgumentException("Missing approval decision");
        }

        String normalized = decision.trim().toUpperCase(Locale.ROOT);
        if (!"APPROVED".equals(normalized) && !"REJECTED".equals(normalized)) {
            throw new IllegalArgumentException("Invalid approval decision");
        }

        return normalized;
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
