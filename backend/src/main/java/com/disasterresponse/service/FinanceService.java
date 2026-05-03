package com.disasterresponse.service;

import com.disasterresponse.dto.request.DonationRequest;
import com.disasterresponse.dto.request.ExpenseRequest;
import com.disasterresponse.dto.response.FinancialSummaryResponse;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.Transaction;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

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
    private final ApprovalRepository approvalRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Transactional
    public Transaction recordDonation(DonationRequest request, Long officerId) {
        Transaction transaction = transactionRepository.save(Transaction.builder()
                .transactionType("DONATION")
                .amount(request.getAmount())
                .reportId(request.getReportId())
                .description(buildDonationDescription(request))
                .recordedBy(officerId)
                .isApproved(false)
                .build());

        ApprovalRequest approvalRequest = approvalRepository.save(ApprovalRequest.builder()
                .requestType("FINANCIAL")
                .referenceId(transaction.getTransactionId())
                .requestedBy(officerId)
                .status("PENDING")
                .requestedAt(LocalDateTime.now())
                .build());

        auditService.logAction(officerId, "RECORD_DONATION", "Transactions", transaction.getTransactionId());
        notificationService.notifyApprover("FINANCIAL", approvalRequest.getRequestId());
        return transaction;
    }

    @Transactional
    public Transaction recordExpense(ExpenseRequest request, Long officerId) {
        if (request.getReportId() != null) {
            BigDecimal approvedDonations = transactionRepository.sumApprovedByTypeForReport("DONATION", request.getReportId());
            BigDecimal approvedExpenses = transactionRepository.sumApprovedByTypeForReport("EXPENSE", request.getReportId());
            BigDecimal projectedExpenses = approvedExpenses.add(request.getAmount());
            if (projectedExpenses.compareTo(approvedDonations) > 0) {
                auditService.logAction(officerId, "BUDGET_WARNING", "Transactions", request.getReportId());
            }
        }

        Transaction transaction = transactionRepository.save(Transaction.builder()
                .transactionType("EXPENSE")
                .amount(request.getAmount())
                .reportId(request.getReportId())
                .description(buildExpenseDescription(request))
                .recordedBy(officerId)
                .isApproved(false)
                .build());

        ApprovalRequest approvalRequest = approvalRepository.save(ApprovalRequest.builder()
                .requestType("FINANCIAL")
                .referenceId(transaction.getTransactionId())
                .requestedBy(officerId)
                .status("PENDING")
                .requestedAt(LocalDateTime.now())
                .build());

        auditService.logAction(officerId, "RECORD_EXPENSE", "Transactions", transaction.getTransactionId());
        notificationService.notifyApprover("FINANCIAL", approvalRequest.getRequestId());
        return transaction;
    }

    @Transactional
    public Transaction approveTransaction(Long approvalId, Long approverId, String remarks) {
        ApprovalRequest approvalRequest = approvalRepository.findByIdForUpdate(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));

        if (!"FINANCIAL".equals(approvalRequest.getRequestType())) {
            throw new IllegalArgumentException("Approval request does not belong to financial workflow");
        }

        if (!"PENDING".equals(approvalRequest.getStatus())) {
            throw new InvalidTransitionException("Approval request has already been reviewed");
        }

        if (approvalRequest.getRequestedBy().equals(approverId)) {
            throw new IllegalArgumentException("You cannot approve your own financial transaction");
        }

        Transaction transaction = transactionRepository.findById(approvalRequest.getReferenceId())
                .orElseThrow(() -> new ResourceNotFoundException("Financial transaction not found"));

        approvalRequest.setStatus("APPROVED");
        approvalRequest.setReviewedBy(approverId);
        approvalRequest.setReviewedAt(LocalDateTime.now());
        approvalRequest.setRemarks(StringUtils.hasText(remarks) ? remarks.trim() : null);
        approvalRepository.save(approvalRequest);

        transaction.setApproved(true);
        Transaction approvedTransaction = transactionRepository.save(transaction);
        auditService.logAction(approverId, "APPROVE_FINANCIAL_TRANSACTION", "Transactions", approvedTransaction.getTransactionId());
        notificationService.notifyRequester(approvalRequest.getRequestedBy(), "APPROVED");
        return approvedTransaction;
    }

    public FinancialSummaryResponse getFinancialSummary(LocalDateTime from, LocalDateTime to) {
        return getFinancialSummary(from, to, null);
    }

    public FinancialSummaryResponse getFinancialSummary(LocalDateTime from, LocalDateTime to, Long reportId) {
        validateRange(from, to);

        LocalDate fromDate = from.toLocalDate();
        LocalDate toDate = to.toLocalDate();

        BigDecimal totalDonations = transactionRepository.sumApprovedByTypeFromSummary("DONATION", reportId, fromDate, toDate);
        BigDecimal totalExpenses = transactionRepository.sumApprovedByTypeFromSummary("EXPENSE", reportId, fromDate, toDate);
        BigDecimal totalProcurement = transactionRepository.sumApprovedByTypeFromSummary("PROCUREMENT", reportId, fromDate, toDate);

        FinancialSummaryResponse response = new FinancialSummaryResponse();
        response.setTotalDonations(totalDonations);
        response.setTotalExpenses(totalExpenses);
        response.setTotalProcurement(totalProcurement);
        response.setNetBalance(totalDonations.subtract(totalExpenses));
        return response;
    }

    @Transactional
    public Transaction recordProcurement(Long resourceId, int quantity, BigDecimal totalCost, Long managerId) {
        return transactionRepository.save(Transaction.builder()
                .transactionType("PROCUREMENT")
                .amount(totalCost)
                .description(buildProcurementDescription(resourceId, quantity, totalCost))
                .recordedBy(managerId)
                .transactionDate(LocalDateTime.now())
                .isApproved(true)
                .build());
    }

    private void validateRange(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both from and to date-time values are required");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("The to date-time must be greater than or equal to from date-time");
        }
    }

    private String buildDonationDescription(DonationRequest request) {
        return ("DONOR: " + request.getDonorName()
                + (StringUtils.hasText(request.getDescription()) ? " | NOTES: " + request.getDescription().trim() : ""))
                .trim();
    }

    private String buildExpenseDescription(ExpenseRequest request) {
        return ("CATEGORY: " + request.getCategory().trim().toUpperCase(Locale.ROOT)
                + " | VENDOR: " + request.getVendor().trim()
                + (StringUtils.hasText(request.getDescription()) ? " | NOTES: " + request.getDescription().trim() : ""))
                .trim();
    }

    private String buildProcurementDescription(Long resourceId, int quantity, BigDecimal totalCost) {
        return ("RESOURCE: " + resourceId
                + " | QUANTITY: " + quantity
                + " | COST: PKR " + totalCost)
                .trim();
    }
}
