package com.disasterresponse.service;

import com.disasterresponse.dto.request.DonationRequest;
import com.disasterresponse.dto.request.ExpenseRequest;
import com.disasterresponse.dto.response.FinancialSummaryResponse;
import com.disasterresponse.model.Transaction;
import com.disasterresponse.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * UC-18: recordDonation()     — insert DONATION transaction, create approval
 * UC-19: recordExpense()      — insert EXPENSE transaction, check budget, create approval
 * UC-20: approveTransaction() — update is_approved = true, DB trigger logs to AuditLog
 * UC-21: getFinancialSummary()— query vw_FinanceSummary view, compute net balance
 */
@Service
@RequiredArgsConstructor
public class FinanceService {

    private final TransactionRepository transactionRepository;
    private final ApprovalService approvalService;
    private final AuditService auditService;

    @Transactional
    public Transaction recordDonation(DonationRequest request, Long officerId) {
        // TODO: insert DONATION transaction (isApproved=false), create FINANCIAL approval, log
        throw new UnsupportedOperationException("recordDonation() not yet implemented");
    }

    @Transactional
    public Transaction recordExpense(ExpenseRequest request, Long officerId) {
        // TODO: insert EXPENSE transaction (isApproved=false), check budget, create approval, log
        throw new UnsupportedOperationException("recordExpense() not yet implemented");
    }

    @Transactional
    public Transaction approveTransaction(Long approvalId, Long approverId, String remarks) {
        // TODO:
        // 1. Validate approverId != transaction.recordedBy
        // 2. Update ApprovalRequest → APPROVED
        // 3. Update Transaction: isApproved = true (DB trigger fires → AuditLog)
        throw new UnsupportedOperationException("approveTransaction() not yet implemented");
    }

    public FinancialSummaryResponse getFinancialSummary(LocalDateTime from, LocalDateTime to) {
        // TODO: query vw_FinanceSummary / approved transactions, group, compute net balance
        throw new UnsupportedOperationException("getFinancialSummary() not yet implemented");
    }

    /** Called by ResourceService.restockResource() — records a PROCUREMENT transaction */
    @Transactional
    public Transaction recordProcurement(Long resourceId, int quantity, Long managerId) {
        // TODO: insert PROCUREMENT transaction
        throw new UnsupportedOperationException("recordProcurement() not yet implemented");
    }
}
