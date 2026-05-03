package com.disasterresponse.service;

import com.disasterresponse.dto.response.FinancialSummaryResponse;
import com.disasterresponse.model.Transaction;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceServiceTests {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private ApprovalRepository approvalRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private FinanceService financeService;

    @Test
    void getFinancialSummaryUsesSummaryViewTotalsAndComputesNetBalance() {
        LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 5, 31, 23, 59, 59);
        LocalDate fromDate = LocalDate.of(2026, 5, 1);
        LocalDate toDate = LocalDate.of(2026, 5, 31);

        when(transactionRepository.sumApprovedByTypeFromSummary("DONATION", 3L, fromDate, toDate))
                .thenReturn(new BigDecimal("1200.00"));
        when(transactionRepository.sumApprovedByTypeFromSummary("EXPENSE", 3L, fromDate, toDate))
                .thenReturn(new BigDecimal("300.00"));
        when(transactionRepository.sumApprovedByTypeFromSummary("PROCUREMENT", 3L, fromDate, toDate))
                .thenReturn(new BigDecimal("450.00"));

        FinancialSummaryResponse summary = financeService.getFinancialSummary(from, to, 3L);

        assertThat(summary.getTotalDonations()).isEqualByComparingTo("1200.00");
        assertThat(summary.getTotalExpenses()).isEqualByComparingTo("300.00");
        assertThat(summary.getTotalProcurement()).isEqualByComparingTo("450.00");
        assertThat(summary.getNetBalance()).isEqualByComparingTo("900.00");
        verify(transactionRepository).sumApprovedByTypeFromSummary("DONATION", 3L, fromDate, toDate);
        verify(transactionRepository).sumApprovedByTypeFromSummary("EXPENSE", 3L, fromDate, toDate);
        verify(transactionRepository).sumApprovedByTypeFromSummary("PROCUREMENT", 3L, fromDate, toDate);
    }

    @Test
    void recordProcurementStoresMonetaryCostAndMarksRowApproved() {
        when(transactionRepository.save(org.mockito.ArgumentMatchers.any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Transaction transaction = financeService.recordProcurement(4L, 9, new BigDecimal("4500.00"), 3L);

        assertThat(transaction.getTransactionType()).isEqualTo("PROCUREMENT");
        assertThat(transaction.getAmount()).isEqualByComparingTo("4500.00");
        assertThat(transaction.isApproved()).isTrue();
        assertThat(transaction.getRecordedBy()).isEqualTo(3L);
        assertThat(transaction.getDescription()).contains("QUANTITY: 9");
        assertThat(transaction.getDescription()).contains("COST: PKR 4500.00");
    }
}
