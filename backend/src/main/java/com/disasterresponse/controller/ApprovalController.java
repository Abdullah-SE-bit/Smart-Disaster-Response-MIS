package com.disasterresponse.controller;

import com.disasterresponse.dto.request.ApprovalReviewRequest;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-22: POST /api/approvals
 * UC-23: PUT  /api/approvals/{id}/review
 * UC-24: GET  /api/approvals/history
 */
@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;
    private final SecurityContextHelper securityContextHelper;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApprovalRequest> submitRequest(
            @RequestParam String requestType,
            @RequestParam Long referenceId) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(approvalService.createApprovalRequest(requestType, referenceId, userId));
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN','FINANCE_OFFICER')")
    public ResponseEntity<ApprovalRequest> reviewRequest(@PathVariable Long id,
                                                          @Valid @RequestBody ApprovalReviewRequest request) {
        Long approverId = securityContextHelper.getCurrentUserId();
        String approverRole = securityContextHelper.getCurrentUserRole();
        return ResponseEntity.ok(approvalService.reviewRequest(id, approverId, approverRole, request.getDecision(), request.getRemarks()));
    }

    @GetMapping("/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ApprovalRequest>> getHistory(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String requestType) {
        Long userId = securityContextHelper.getCurrentUserId();
        String role  = securityContextHelper.getCurrentUserRole();
        return ResponseEntity.ok(approvalService.getApprovalHistory(status, requestType, userId, role));
    }
}
