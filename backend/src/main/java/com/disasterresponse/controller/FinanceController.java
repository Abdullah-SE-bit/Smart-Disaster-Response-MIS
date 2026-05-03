package com.disasterresponse.controller;

import com.disasterresponse.dto.request.ApprovalReviewRequest;
import com.disasterresponse.dto.request.DonationRequest;
import com.disasterresponse.dto.request.ExpenseRequest;
import com.disasterresponse.dto.response.FinancialSummaryResponse;
import com.disasterresponse.model.Transaction;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.FinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * UC-18: POST /api/finance/donations
 * UC-19: POST /api/finance/expenses
 * UC-20: PUT  /api/finance/approvals/{id}/approve
 * UC-21: GET  /api/finance/summary
 */
@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {

    private final FinanceService financeService;
    private final SecurityContextHelper securityContextHelper;

    @PostMapping("/donations")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    public ResponseEntity<Transaction> recordDonation(@Valid @RequestBody DonationRequest request) {
        Long officerId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(financeService.recordDonation(request, officerId));
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    public ResponseEntity<Transaction> recordExpense(@Valid @RequestBody ExpenseRequest request) {
        Long officerId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(financeService.recordExpense(request, officerId));
    }

    @PutMapping("/approvals/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Transaction> approveTransaction(@PathVariable Long id,
                                                           @Valid @RequestBody ApprovalReviewRequest request) {
        Long approverId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(financeService.approveTransaction(id, approverId, request.getRemarks()));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('FINANCE_OFFICER','ADMIN')")
    public ResponseEntity<FinancialSummaryResponse> getSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long reportId) {
        return ResponseEntity.ok(financeService.getFinancialSummary(from, to, reportId));
    }
}
