package com.disasterresponse.controller;

import com.disasterresponse.dto.request.ApprovalReviewRequest;
import com.disasterresponse.dto.request.ResourceAllocationRequest;
import com.disasterresponse.dto.request.RestockRequest;
import com.disasterresponse.dto.response.ResourceInventoryResponse;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-10: GET  /api/resources
 * UC-11: POST /api/resources/allocate
 * UC-12: PUT  /api/approvals/{id}/approve
 * UC-13: PUT  /api/resources/dispatch/{allocationId}
 * UC-14: POST /api/resources/{id}/restock
 */
@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;
    private final SecurityContextHelper securityContextHelper;

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN')")
    public ResponseEntity<List<ResourceInventoryResponse>> getInventory(
            @RequestParam(required = false) Long warehouseId) {
        return ResponseEntity.ok(resourceService.getInventory(warehouseId));
    }

    @PostMapping("/allocate")
    @PreAuthorize("hasAnyRole('OPERATOR','FIELD_OFFICER','ADMIN')")
    public ResponseEntity<ResourceAllocation> requestAllocation(
            @Valid @RequestBody ResourceAllocationRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.requestAllocation(request, userId));
    }

    @PutMapping("/approvals/{id}/approve")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN')")
    public ResponseEntity<ResourceAllocation> approveAllocation(@PathVariable Long id,
                                                                 @Valid @RequestBody ApprovalReviewRequest request) {
        Long managerId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(resourceService.approveAllocation(id, managerId, request.getRemarks()));
    }

    @PutMapping("/dispatch/{allocationId}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN')")
    public ResponseEntity<ResourceAllocation> dispatch(@PathVariable Long allocationId) {
        Long managerId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(resourceService.dispatchResources(allocationId, managerId));
    }

    @PostMapping("/{id}/restock")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN')")
    public ResponseEntity<Resource> restock(@PathVariable Long id,
                                             @Valid @RequestBody RestockRequest request) {
        Long managerId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(resourceService.restockResource(id, request, managerId));
    }
}
