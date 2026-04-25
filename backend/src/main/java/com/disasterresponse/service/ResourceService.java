package com.disasterresponse.service;

import com.disasterresponse.dto.request.ResourceAllocationRequest;
import com.disasterresponse.dto.request.RestockRequest;
import com.disasterresponse.dto.response.ResourceInventoryResponse;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * UC-10: getInventory()         — list resources with low-stock flags
 * UC-11: requestAllocation()    — validate stock, insert PENDING allocation, create approval
 * UC-12: approveAllocation()    — update approval + allocation to APPROVED
 * UC-13: dispatchResources()    — ACID transaction: status → DISPATCHED, DB trigger deducts stock
 * UC-14: restockResource()      — ACID transaction: increment quantity, record PROCUREMENT transaction
 */
@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final ResourceAllocationRepository allocationRepository;
    private final WarehouseRepository warehouseRepository;
    private final ApprovalService approvalService;
    private final AuditService auditService;
    private final FinanceService financeService;

    public List<ResourceInventoryResponse> getInventory(Long warehouseId) {
        // TODO: fetch resources, merge low-stock flags, map to response DTOs
        throw new UnsupportedOperationException("getInventory() not yet implemented");
    }

    @Transactional
    public ResourceAllocation requestAllocation(ResourceAllocationRequest request, Long userId) {
        // TODO:
        // 1. Validate stock >= requested quantity
        // 2. Insert ResourceAllocation (status = PENDING)
        // 3. approvalService.createApprovalRequest("RESOURCE_DISPATCH", allocationId, userId)
        // 4. Log action
        throw new UnsupportedOperationException("requestAllocation() not yet implemented");
    }

    @Transactional
    public ResourceAllocation approveAllocation(Long approvalId, Long managerId, String remarks) {
        // TODO:
        // 1. Validate stock still sufficient
        // 2. Update ApprovalRequest → APPROVED
        // 3. Update ResourceAllocation → APPROVED
        // 4. Log action
        throw new UnsupportedOperationException("approveAllocation() not yet implemented");
    }

    @Transactional
    public ResourceAllocation dispatchResources(Long allocationId, Long managerId) {
        // TODO:
        // 1. Lock allocation row, confirm status == APPROVED
        // 2. Update status → DISPATCHED
        //    (DB trigger fires: quantity -= dispatched_qty; rolls back if negative)
        // 3. Log action
        throw new UnsupportedOperationException("dispatchResources() not yet implemented");
    }

    @Transactional
    public Resource restockResource(Long resourceId, RestockRequest request, Long managerId) {
        // TODO:
        // 1. Validate quantity > 0
        // 2. resourceRepository.incrementQuantity(resourceId, quantity)
        // 3. financeService.recordProcurement(resourceId, quantity, managerId)
        // 4. Log action
        throw new UnsupportedOperationException("restockResource() not yet implemented");
    }
}
