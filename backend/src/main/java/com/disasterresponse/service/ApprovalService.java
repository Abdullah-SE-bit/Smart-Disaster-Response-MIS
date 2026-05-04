package com.disasterresponse.service;

import com.disasterresponse.dto.response.ApprovalResponse;
import com.disasterresponse.exception.AuthorizationException;
import com.disasterresponse.exception.InsufficientStockException;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.model.RescueTeam;
import com.disasterresponse.model.TeamAssignment;
import com.disasterresponse.model.Transaction;
import com.disasterresponse.model.User;
import com.disasterresponse.model.Warehouse;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.TeamAssignmentRepository;
import com.disasterresponse.repository.TeamRepository;
import com.disasterresponse.repository.TransactionRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final TransactionRepository transactionRepository;
    private final EmergencyRepository emergencyRepository;
    private final WarehouseRepository warehouseRepository;
    private final UserRepository userRepository;

    @Value("${app.approvals.escalation-minutes:60}")
    private long escalationMinutes;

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

        request.setStatus(normalizedDecision);
        request.setReviewedBy(approverId);
        request.setReviewedAt(LocalDateTime.now());
        request.setRemarks(normalizedRemarks);
        ApprovalRequest persistedRequest = approvalRepository.saveAndFlush(request);

        if ("APPROVED".equals(normalizedDecision)) {
            executeApprovedAction(persistedRequest, approverId);
        } else {
            executeRejectedAction(persistedRequest);
        }

        auditService.logAction(
                approverId,
                "APPROVED".equals(normalizedDecision) ? "APPROVE_REQUEST" : "REJECT_REQUEST",
                "ApprovalRequests",
                requestId
        );
        notificationService.notifyRequester(request.getRequestedBy(), normalizedDecision);
        return persistedRequest;
    }

    @Transactional(readOnly = true)
    public List<ApprovalResponse> getApprovalHistory(String status,
                                                     String requestType,
                                                     LocalDateTime from,
                                                     LocalDateTime to,
                                                     Long userId,
                                                     String role) {
        String normalizedStatus = normalizeOptionalStatus(status);
        String normalizedRequestType = normalizeOptionalRequestType(requestType);
        LocalDateTime effectiveFrom = from;
        LocalDateTime effectiveTo = to;

        List<ApprovalRequest> approvals = approvalRepository.findAll().stream()
                .filter(request -> normalizedStatus == null || normalizedStatus.equals(request.getStatus()))
                .filter(request -> normalizedRequestType == null || normalizedRequestType.equals(request.getRequestType()))
                .filter(request -> effectiveFrom == null || !request.getRequestedAt().isBefore(effectiveFrom))
                .filter(request -> effectiveTo == null || !request.getRequestedAt().isAfter(effectiveTo))
                .filter(request -> canViewRequest(request, userId, role))
                .sorted(Comparator.comparing(ApprovalRequest::getRequestedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        return mapApprovalResponses(approvals);
    }

    private List<ApprovalResponse> mapApprovalResponses(List<ApprovalRequest> approvals) {
        if (approvals.isEmpty()) {
            return List.of();
        }

        Map<Long, String> userNames = resolveUserNames(extractUserIds(approvals));
        Map<Long, ResourceAllocation> allocationsById = resourceAllocationRepository.findAllById(extractReferenceIds(approvals, "RESOURCE_DISPATCH"))
                .stream()
                .collect(Collectors.toMap(ResourceAllocation::getAllocationId, Function.identity()));
        Map<Long, TeamAssignment> assignmentsById = teamAssignmentRepository.findAllById(extractReferenceIds(approvals, "TEAM_DEPLOYMENT"))
                .stream()
                .collect(Collectors.toMap(TeamAssignment::getAssignmentId, Function.identity()));
        Map<Long, Transaction> transactionsById = transactionRepository.findAllById(extractReferenceIds(approvals, "FINANCIAL"))
                .stream()
                .collect(Collectors.toMap(Transaction::getTransactionId, Function.identity()));

        Map<Long, Resource> resourcesById = resourceRepository.findAllById(allocationsById.values().stream()
                        .map(ResourceAllocation::getResourceId)
                        .filter(id -> id != null && id > 0)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .stream()
                .collect(Collectors.toMap(Resource::getResourceId, Function.identity()));
        Map<Long, Warehouse> warehousesById = warehouseRepository.findAllById(resourcesById.values().stream()
                        .map(Resource::getWarehouseId)
                        .filter(id -> id != null && id > 0)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Function.identity()));
        Map<Long, RescueTeam> teamsById = teamRepository.findAllById(assignmentsById.values().stream()
                        .map(TeamAssignment::getTeamId)
                        .filter(id -> id != null && id > 0)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .stream()
                .collect(Collectors.toMap(RescueTeam::getTeamId, Function.identity()));
        Map<Long, EmergencyReport> reportsById = emergencyRepository.findAllById(collectReportIds(allocationsById.values(), assignmentsById.values(), transactionsById.values()))
                .stream()
                .collect(Collectors.toMap(EmergencyReport::getReportId, Function.identity()));

        LocalDateTime now = LocalDateTime.now();
        return approvals.stream()
                .map(request -> toApprovalResponse(
                        request,
                        userNames,
                        allocationsById,
                        resourcesById,
                        warehousesById,
                        assignmentsById,
                        teamsById,
                        transactionsById,
                        reportsById,
                        now
                ))
                .toList();
    }

    private ApprovalResponse toApprovalResponse(ApprovalRequest request,
                                                Map<Long, String> userNames,
                                                Map<Long, ResourceAllocation> allocationsById,
                                                Map<Long, Resource> resourcesById,
                                                Map<Long, Warehouse> warehousesById,
                                                Map<Long, TeamAssignment> assignmentsById,
                                                Map<Long, RescueTeam> teamsById,
                                                Map<Long, Transaction> transactionsById,
                                                Map<Long, EmergencyReport> reportsById,
                                                LocalDateTime now) {
        Long pendingAgeMinutes = null;
        boolean escalated = false;
        if ("PENDING".equals(request.getStatus()) && request.getRequestedAt() != null) {
            pendingAgeMinutes = Math.max(0, ChronoUnit.MINUTES.between(request.getRequestedAt(), now));
            escalated = pendingAgeMinutes >= escalationMinutes;
        }

        ApprovalResponse.ApprovalResponseBuilder builder = ApprovalResponse.builder()
                .requestId(request.getRequestId())
                .requestType(request.getRequestType())
                .referenceId(request.getReferenceId())
                .status(request.getStatus())
                .requestedBy(request.getRequestedBy())
                .requesterName(userNames.get(request.getRequestedBy()))
                .reviewedBy(request.getReviewedBy())
                .reviewerName(userNames.get(request.getReviewedBy()))
                .requestedAt(request.getRequestedAt())
                .reviewedAt(request.getReviewedAt())
                .remarks(request.getRemarks())
                .approverRole(determineApproverRole(request.getRequestType(), escalated))
                .pendingAgeMinutes(pendingAgeMinutes)
                .escalated(escalated);

        switch (request.getRequestType()) {
            case "RESOURCE_DISPATCH" -> populateResourceContext(builder, allocationsById.get(request.getReferenceId()), resourcesById, warehousesById, reportsById);
            case "TEAM_DEPLOYMENT" -> populateTeamContext(builder, assignmentsById.get(request.getReferenceId()), teamsById, reportsById);
            case "FINANCIAL" -> populateFinancialContext(builder, transactionsById.get(request.getReferenceId()), reportsById);
            default -> {
            }
        }

        return builder.build();
    }

    private void populateResourceContext(ApprovalResponse.ApprovalResponseBuilder builder,
                                         ResourceAllocation allocation,
                                         Map<Long, Resource> resourcesById,
                                         Map<Long, Warehouse> warehousesById,
                                         Map<Long, EmergencyReport> reportsById) {
        if (allocation == null) {
            return;
        }

        Resource resource = resourcesById.get(allocation.getResourceId());
        Warehouse warehouse = resource == null ? null : warehousesById.get(resource.getWarehouseId());
        EmergencyReport report = reportsById.get(allocation.getReportId());

        builder.reportId(allocation.getReportId())
                .reportLocation(report == null ? null : report.getLocation())
                .reportStatus(report == null ? null : report.getStatus())
                .resourceId(allocation.getResourceId())
                .resourceType(resource == null ? null : resource.getResourceType())
                .quantityRequested(allocation.getQuantityDispatched())
                .quantityConsumed(allocation.getQuantityConsumed())
                .currentQuantity(resource == null ? null : resource.getQuantity())
                .thresholdLevel(resource == null ? null : resource.getThresholdLevel())
                .warehouseName(warehouse == null ? null : warehouse.getName());
    }

    private void populateTeamContext(ApprovalResponse.ApprovalResponseBuilder builder,
                                     TeamAssignment assignment,
                                     Map<Long, RescueTeam> teamsById,
                                     Map<Long, EmergencyReport> reportsById) {
        if (assignment == null) {
            return;
        }

        RescueTeam team = teamsById.get(assignment.getTeamId());
        EmergencyReport report = reportsById.get(assignment.getReportId());

        builder.reportId(assignment.getReportId())
                .reportLocation(report == null ? null : report.getLocation())
                .reportStatus(report == null ? null : report.getStatus())
                .teamId(assignment.getTeamId())
                .teamName(team == null ? null : team.getTeamName())
                .teamType(team == null ? null : team.getTeamType())
                .currentLocation(team == null ? null : team.getCurrentLocation())
                .teamStatus(team == null ? null : team.getStatus())
                .assignmentStatus(assignment.getStatus());
    }

    private void populateFinancialContext(ApprovalResponse.ApprovalResponseBuilder builder,
                                          Transaction transaction,
                                          Map<Long, EmergencyReport> reportsById) {
        if (transaction == null) {
            return;
        }

        EmergencyReport report = transaction.getReportId() == null ? null : reportsById.get(transaction.getReportId());
        builder.reportId(transaction.getReportId())
                .reportLocation(report == null ? null : report.getLocation())
                .reportStatus(report == null ? null : report.getStatus())
                .transactionType(transaction.getTransactionType())
                .transactionAmount(transaction.getAmount())
                .transactionDescription(transaction.getDescription());
    }

    private Set<Long> extractReferenceIds(List<ApprovalRequest> approvals, String requestType) {
        return approvals.stream()
                .filter(request -> requestType.equals(request.getRequestType()))
                .map(ApprovalRequest::getReferenceId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> extractUserIds(List<ApprovalRequest> approvals) {
        return approvals.stream()
                .flatMap(request -> java.util.stream.Stream.of(request.getRequestedBy(), request.getReviewedBy()))
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> collectReportIds(Collection<ResourceAllocation> allocations,
                                       Collection<TeamAssignment> assignments,
                                       Collection<Transaction> transactions) {
        Set<Long> ids = allocations.stream()
                .map(ResourceAllocation::getReportId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assignments.stream()
                .map(TeamAssignment::getReportId)
                .filter(id -> id != null && id > 0)
                .forEach(ids::add);
        transactions.stream()
                .map(Transaction::getReportId)
                .filter(id -> id != null && id > 0)
                .forEach(ids::add);
        return ids;
    }

    private Map<Long, String> resolveUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }

        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(
                        User::getUserId,
                        user -> StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getUsername()
                ));
    }

    private boolean canViewRequest(ApprovalRequest request, Long userId, String role) {
        String normalizedRole = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        return switch (normalizedRole) {
            case "ADMIN" -> true;
            case "WAREHOUSE_MANAGER" -> "RESOURCE_DISPATCH".equals(request.getRequestType())
                    || isSameUser(request.getRequestedBy(), userId)
                    || isSameUser(request.getReviewedBy(), userId);
            case "FINANCE_OFFICER" -> "FINANCIAL".equals(request.getRequestType())
                    || isSameUser(request.getRequestedBy(), userId)
                    || isSameUser(request.getReviewedBy(), userId);
            default -> isSameUser(request.getRequestedBy(), userId);
        };
    }

    private boolean isSameUser(Long first, Long second) {
        return first != null && first.equals(second);
    }

    private void executeApprovedAction(ApprovalRequest request, Long approverId) {
        switch (request.getRequestType()) {
            case "RESOURCE_DISPATCH" -> approveResourceDispatch(request, approverId);
            case "TEAM_DEPLOYMENT" -> approveTeamDeployment(request, approverId);
            case "FINANCIAL" -> approveFinancialTransaction(request, approverId);
            default -> throw new UnsupportedOperationException(
                    "Approval execution for request type " + request.getRequestType() + " is not yet implemented"
            );
        }
    }

    private void executeRejectedAction(ApprovalRequest request) {
        switch (request.getRequestType()) {
            case "RESOURCE_DISPATCH" -> rejectResourceDispatch(request);
            case "TEAM_DEPLOYMENT" -> rejectTeamDeployment(request);
            case "FINANCIAL" -> rejectFinancialTransaction(request);
            default -> {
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
        auditService.logAction(approverId, "APPROVE_ALLOCATION", "ResourceAllocations", allocation.getAllocationId());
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

    private void approveFinancialTransaction(ApprovalRequest request, Long approverId) {
        Transaction transaction = transactionRepository.findById(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Financial transaction not found"));

        if (transaction.isApproved()) {
            throw new InvalidTransitionException("Financial transaction has already been approved");
        }

        transaction.setApproved(true);
        transactionRepository.save(transaction);
        auditService.logAction(approverId, "APPROVE_FINANCIAL_TRANSACTION", "Transactions", transaction.getTransactionId());
    }

    private void rejectFinancialTransaction(ApprovalRequest request) {
        Transaction transaction = transactionRepository.findById(request.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Financial transaction not found"));

        if (transaction.isApproved()) {
            throw new InvalidTransitionException("Financial transaction has already been approved");
        }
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

    private String determineApproverRole(String requestType, boolean escalated) {
        return switch (requestType) {
            case "RESOURCE_DISPATCH" -> escalated ? "WAREHOUSE_MANAGER / ADMIN" : "WAREHOUSE_MANAGER";
            case "TEAM_DEPLOYMENT", "FINANCIAL" -> "ADMIN";
            default -> "UNKNOWN";
        };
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
}
