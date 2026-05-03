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
 * UC-18: recordDonation()     - insert DONATION transaction, create approval
 * UC-19: recordExpense()      - insert EXPENSE transaction, check budget, create approval
 * UC-20: approveTransaction() - update is_approved = true, DB trigger logs to AuditLog
 * UC-21: getFinancialSummary()- query vw_FinanceSummary view, compute net balance
 */
@Service
@RequiredArgsConstructor
public class FinanceService {

    private final TransactionRepository transactionRepository;
    private final ApprovalService approvalService;
    private final AuditService auditService;

    @Transactional
    public Transaction recordDonation(DonationRequest request, Long officerId) {
        throw new UnsupportedOperationException("recordDonation() not yet implemented");
    }

    @Transactional
    public Transaction recordExpense(ExpenseRequest request, Long officerId) {
        throw new UnsupportedOperationException("recordExpense() not yet implemented");
    }

    @Transactional
    public Transaction approveTransaction(Long approvalId, Long approverId, String remarks) {
        throw new UnsupportedOperationException("approveTransaction() not yet implemented");
    }

    public FinancialSummaryResponse getFinancialSummary(LocalDateTime from, LocalDateTime to) {
        throw new UnsupportedOperationException("getFinancialSummary() not yet implemented");
    }

    @Transactional
    public Transaction recordProcurement(Long resourceId, int quantity, Long managerId) {
        return transactionRepository.save(Transaction.builder()
                .transactionType("PROCUREMENT")
                .amount(BigDecimal.valueOf(quantity))
                .description("Restocked resource #" + resourceId + " with quantity " + quantity)
                .recordedBy(managerId)
                .transactionDate(LocalDateTime.now())
                .isApproved(true)
                .build());
    }
}
