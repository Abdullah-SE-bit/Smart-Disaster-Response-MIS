package com.disasterresponse.service;

import com.disasterresponse.dto.request.ResourceAllocationRequest;
import com.disasterresponse.dto.request.RestockRequest;
import com.disasterresponse.dto.response.ResourceAllocationResponse;
import com.disasterresponse.dto.response.ResourceInventoryResponse;
import com.disasterresponse.exception.InsufficientStockException;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.model.User;
import com.disasterresponse.model.Warehouse;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * UC-10: getInventory()      - list resources with low-stock flags
 * UC-11: requestAllocation() - validate stock, insert PENDING allocation, create approval
 * UC-12: reviewAllocation()  - approve or reject a resource request
 * UC-13: dispatchResources() - status -> DISPATCHED, DB trigger deducts stock
 * UC-14: restockResource()   - increment quantity, record PROCUREMENT transaction
 */
@Service
@RequiredArgsConstructor
public class ResourceService {

    private static final Set<String> RESOURCE_TYPES = Set.of("FOOD", "WATER", "MEDICINE", "SHELTER");
    private static final Set<String> ALLOCATION_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED", "DISPATCHED");
    private static final Set<String> REVIEW_DECISIONS = Set.of("APPROVED", "REJECTED");

    private final ResourceRepository resourceRepository;
    private final ResourceAllocationRepository allocationRepository;
    private final WarehouseRepository warehouseRepository;
    private final ApprovalRepository approvalRepository;
    private final EmergencyRepository emergencyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final FinanceService financeService;

    @Transactional(readOnly = true)
    public List<ResourceInventoryResponse> getInventory(Long warehouseId, String resourceType) {
        String normalizedResourceType = normalizeOptionalResourceType(resourceType);
        validateWarehouseFilter(warehouseId);

        List<Resource> inventory = loadInventory(warehouseId, normalizedResourceType);
        Set<Long> lowStockIds = resourceRepository.findLowStockResources().stream()
                .map(Resource::getResourceId)
                .collect(Collectors.toSet());
        Map<Long, String> warehouseNames = resolveWarehouseNames(inventory);

        return inventory.stream()
                .sorted(Comparator.comparing(Resource::getWarehouseId)
                        .thenComparing(Resource::getResourceType)
                        .thenComparing(Resource::getResourceId))
                .map(resource -> {
                    ResourceInventoryResponse response = new ResourceInventoryResponse();
                    response.setResourceId(resource.getResourceId());
                    response.setResourceType(resource.getResourceType());
                    response.setQuantity(resource.getQuantity());
                    response.setThresholdLevel(resource.getThresholdLevel());
                    response.setLowStock(lowStockIds.contains(resource.getResourceId()));
                    response.setWarehouseId(resource.getWarehouseId());
                    response.setWarehouseName(warehouseNames.get(resource.getWarehouseId()));
                    return response;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResourceAllocationResponse> getAllocations(String status, Long reportId) {
        String normalizedStatus = normalizeOptionalAllocationStatus(status);
        validateReportFilter(reportId);

        List<ResourceAllocation> allocations = loadAllocations(normalizedStatus, reportId);
        if (allocations.isEmpty()) {
            return List.of();
        }

        Map<Long, Resource> resourcesById = resourceRepository.findAllById(extractIds(allocations, ResourceAllocation::getResourceId)).stream()
                .collect(Collectors.toMap(Resource::getResourceId, Function.identity()));
        Map<Long, Warehouse> warehousesById = warehouseRepository.findAllById(
                        resourcesById.values().stream().map(Resource::getWarehouseId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Function.identity()));
        Map<Long, EmergencyReport> reportsById = emergencyRepository.findAllById(extractIds(allocations, ResourceAllocation::getReportId)).stream()
                .collect(Collectors.toMap(EmergencyReport::getReportId, Function.identity()));
        Map<Long, ApprovalRequest> approvalsByAllocationId = approvalRepository
                .findByRequestTypeAndReferenceIdIn("RESOURCE_DISPATCH", extractIds(allocations, ResourceAllocation::getAllocationId))
                .stream()
                .collect(Collectors.toMap(ApprovalRequest::getReferenceId, Function.identity(), (left, right) -> right));
        Map<Long, String> userNames = resolveUserNames(buildUserIdSet(allocations, approvalsByAllocationId.values()));

        return allocations.stream()
                .map(allocation -> toAllocationResponse(
                        allocation,
                        approvalsByAllocationId.get(allocation.getAllocationId()),
                        resourcesById.get(allocation.getResourceId()),
                        warehousesById,
                        reportsById,
                        userNames
                ))
                .toList();
    }

    @Transactional
    public ResourceAllocation requestAllocation(ResourceAllocationRequest request, Long userId) {
        Resource resource = resourceRepository.findById(request.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        EmergencyReport report = emergencyRepository.findById(request.getReportId())
                .orElseThrow(() -> new ResourceNotFoundException("Emergency report not found"));

        if (!"ACTIVE".equals(report.getStatus())) {
            throw new IllegalArgumentException("Resources can only be requested for active emergency reports");
        }

        if (request.getQuantity() > resource.getQuantity()) {
            throw new InsufficientStockException("Requested quantity exceeds available stock");
        }

        ResourceAllocation savedAllocation = allocationRepository.save(ResourceAllocation.builder()
                .resourceId(resource.getResourceId())
                .reportId(report.getReportId())
                .quantityDispatched(request.getQuantity())
                .quantityConsumed(0)
                .status("PENDING")
                .requestedBy(userId)
                .requestedAt(LocalDateTime.now())
                .build());

        ApprovalRequest approvalRequest = approvalRepository.save(ApprovalRequest.builder()
                .requestType("RESOURCE_DISPATCH")
                .referenceId(savedAllocation.getAllocationId())
                .requestedBy(userId)
                .status("PENDING")
                .requestedAt(LocalDateTime.now())
                .build());

        auditService.logAction(userId, "REQUEST_ALLOCATION", "ResourceAllocations", savedAllocation.getAllocationId());
        notificationService.notifyApprover("RESOURCE_DISPATCH", approvalRequest.getRequestId());
        return savedAllocation;
    }

    @Transactional
    public ResourceAllocation approveAllocation(Long approvalId, Long managerId, String remarks) {
        return reviewAllocation(approvalId, managerId, "APPROVED", remarks);
    }

    @Transactional
    public ResourceAllocation reviewAllocation(Long approvalId, Long managerId, String decision, String remarks) {
        String normalizedDecision = normalizeReviewDecision(decision);
        String normalizedRemarks = normalizeOptionalText(remarks);

        if ("REJECTED".equals(normalizedDecision) && !StringUtils.hasText(normalizedRemarks)) {
            throw new IllegalArgumentException("Remarks are required when rejecting a resource allocation");
        }

        ApprovalRequest approvalRequest = approvalRepository.findById(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));

        if (!"RESOURCE_DISPATCH".equals(approvalRequest.getRequestType())) {
            throw new IllegalArgumentException("Approval request does not belong to resource allocation workflow");
        }

        if (!"PENDING".equals(approvalRequest.getStatus())) {
            throw new InvalidTransitionException("Approval request has already been reviewed");
        }

        ResourceAllocation allocation = allocationRepository.findById(approvalRequest.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource allocation not found"));

        if (!"PENDING".equals(allocation.getStatus())) {
            throw new InvalidTransitionException("Resource allocation is no longer pending review");
        }

        if ("APPROVED".equals(normalizedDecision)) {
            Resource resource = resourceRepository.findById(allocation.getResourceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
            if (allocation.getQuantityDispatched() > resource.getQuantity()) {
                throw new InsufficientStockException("Requested quantity is no longer available in stock");
            }

            allocation.setStatus("APPROVED");
            allocation.setApprovedBy(managerId);
            approvalRequest.setStatus("APPROVED");
            auditService.logAction(managerId, "APPROVE_ALLOCATION", "ApprovalRequests", approvalId);
        } else {
            allocation.setStatus("REJECTED");
            approvalRequest.setStatus("REJECTED");
            auditService.logAction(managerId, "REJECT_ALLOCATION", "ApprovalRequests", approvalId);
        }

        approvalRequest.setReviewedBy(managerId);
        approvalRequest.setReviewedAt(LocalDateTime.now());
        approvalRequest.setRemarks(normalizedRemarks);

        approvalRepository.save(approvalRequest);
        notificationService.notifyRequester(allocation.getRequestedBy(), normalizedDecision);
        return allocationRepository.save(allocation);
    }

    @Transactional
    public ResourceAllocation dispatchResources(Long allocationId, Long managerId) {
        ResourceAllocation allocation = allocationRepository.findByIdForUpdate(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource allocation not found"));

        if (!"APPROVED".equals(allocation.getStatus())) {
            throw new InvalidTransitionException("Only approved allocations can be dispatched");
        }

        allocation.setStatus("DISPATCHED");
        ResourceAllocation dispatchedAllocation = allocationRepository.saveAndFlush(allocation);

        Resource updatedResource = resourceRepository.findById(dispatchedAllocation.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (updatedResource.getQuantity() < 0) {
            throw new InsufficientStockException("Dispatch would reduce stock below zero");
        }

        auditService.logAction(managerId, "DISPATCH_RESOURCE", "ResourceAllocations", allocationId);
        notificationService.notifyRequester(dispatchedAllocation.getRequestedBy(), "DISPATCHED");
        return dispatchedAllocation;
    }

    @Transactional
    public Resource restockResource(Long resourceId, RestockRequest request, Long managerId) {
        if (request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Restock quantity must be greater than zero");
        }

        if (!resourceRepository.existsById(resourceId)) {
            throw new ResourceNotFoundException("Resource not found");
        }

        resourceRepository.incrementQuantity(resourceId, request.getQuantity());
        financeService.recordProcurement(resourceId, request.getQuantity(), request.getTotalCost(), managerId);
        auditService.logAction(managerId, "RESTOCK", "Resources", resourceId);

        return resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
    }

    private List<Resource> loadInventory(Long warehouseId, String resourceType) {
        if (warehouseId != null && resourceType != null) {
            return resourceRepository.findByWarehouseIdAndResourceType(warehouseId, resourceType);
        }
        if (warehouseId != null) {
            return resourceRepository.findByWarehouseId(warehouseId);
        }
        if (resourceType != null) {
            return resourceRepository.findByResourceType(resourceType);
        }
        return resourceRepository.findAll();
    }

    private List<ResourceAllocation> loadAllocations(String status, Long reportId) {
        if (status != null && reportId != null) {
            return allocationRepository.findByReportIdAndStatus(reportId, status).stream()
                    .sorted(Comparator.comparing(ResourceAllocation::getRequestedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }
        if (status != null) {
            return allocationRepository.findByStatusInOrderByRequestedAtDesc(List.of(status));
        }
        if (reportId != null) {
            return allocationRepository.findByReportId(reportId).stream()
                    .sorted(Comparator.comparing(ResourceAllocation::getRequestedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }
        return allocationRepository.findAllByOrderByRequestedAtDesc();
    }

    private void validateWarehouseFilter(Long warehouseId) {
        if (warehouseId != null && !warehouseRepository.existsById(warehouseId)) {
            throw new ResourceNotFoundException("Warehouse not found");
        }
    }

    private void validateReportFilter(Long reportId) {
        if (reportId != null && !emergencyRepository.existsById(reportId)) {
            throw new ResourceNotFoundException("Emergency report not found");
        }
    }

    private Map<Long, String> resolveWarehouseNames(List<Resource> resources) {
        Set<Long> warehouseIds = resources.stream()
                .map(Resource::getWarehouseId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (warehouseIds.isEmpty()) {
            return Map.of();
        }

        return warehouseRepository.findAllById(warehouseIds).stream()
                .collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getName));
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

    private Set<Long> buildUserIdSet(List<ResourceAllocation> allocations, Collection<ApprovalRequest> approvals) {
        Set<Long> userIds = allocations.stream()
                .flatMap(allocation -> java.util.stream.Stream.of(allocation.getRequestedBy(), allocation.getApprovedBy()))
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        approvals.stream()
                .flatMap(approval -> java.util.stream.Stream.of(approval.getRequestedBy(), approval.getReviewedBy()))
                .filter(id -> id != null && id > 0)
                .forEach(userIds::add);

        return userIds;
    }

    private <T> Set<Long> extractIds(List<T> items, Function<T, Long> idExtractor) {
        return items.stream()
                .map(idExtractor)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private ResourceAllocationResponse toAllocationResponse(ResourceAllocation allocation,
                                                            ApprovalRequest approvalRequest,
                                                            Resource resource,
                                                            Map<Long, Warehouse> warehousesById,
                                                            Map<Long, EmergencyReport> reportsById,
                                                            Map<Long, String> userNames) {
        Warehouse warehouse = resource == null ? null : warehousesById.get(resource.getWarehouseId());
        EmergencyReport report = reportsById.get(allocation.getReportId());

        return ResourceAllocationResponse.builder()
                .allocationId(allocation.getAllocationId())
                .approvalId(approvalRequest == null ? null : approvalRequest.getRequestId())
                .resourceId(allocation.getResourceId())
                .resourceType(resource == null ? null : resource.getResourceType())
                .quantityRequested(allocation.getQuantityDispatched())
                .status(allocation.getStatus())
                .warehouseId(resource == null ? null : resource.getWarehouseId())
                .warehouseName(warehouse == null ? null : warehouse.getName())
                .currentQuantity(resource == null ? 0 : resource.getQuantity())
                .thresholdLevel(resource == null ? 0 : resource.getThresholdLevel())
                .reportId(allocation.getReportId())
                .reportLocation(report == null ? null : report.getLocation())
                .reportStatus(report == null ? null : report.getStatus())
                .requestedBy(allocation.getRequestedBy())
                .requesterName(userNames.get(allocation.getRequestedBy()))
                .approvedBy(allocation.getApprovedBy())
                .approverName(userNames.get(allocation.getApprovedBy()))
                .approvalStatus(approvalRequest == null ? null : approvalRequest.getStatus())
                .approvalRemarks(approvalRequest == null ? null : approvalRequest.getRemarks())
                .requestedAt(allocation.getRequestedAt())
                .reviewedAt(approvalRequest == null ? null : approvalRequest.getReviewedAt())
                .build();
    }

    private String normalizeOptionalResourceType(String resourceType) {
        if (!StringUtils.hasText(resourceType)) {
            return null;
        }
        return normalizeResourceType(resourceType);
    }

    private String normalizeResourceType(String resourceType) {
        String normalized = resourceType.trim().toUpperCase(Locale.ROOT);
        if (!RESOURCE_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid resource type");
        }
        return normalized;
    }

    private String normalizeOptionalAllocationStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!ALLOCATION_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid allocation status");
        }

        return normalized;
    }

    private String normalizeReviewDecision(String decision) {
        if (!StringUtils.hasText(decision)) {
            throw new IllegalArgumentException("Missing review decision");
        }

        String normalized = decision.trim().toUpperCase(Locale.ROOT);
        if (!REVIEW_DECISIONS.contains(normalized)) {
            throw new IllegalArgumentException("Invalid review decision");
        }

        return normalized;
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
