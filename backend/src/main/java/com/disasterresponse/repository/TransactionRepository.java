package com.disasterresponse.repository;

import com.disasterresponse.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** UC-18 to UC-21 — uses idx_transaction_date */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByIsApproved(boolean isApproved);
    List<Transaction> findByTransactionType(String type);
    List<Transaction> findByReportId(Long reportId);

    @Query("SELECT t FROM Transaction t WHERE t.transactionDate BETWEEN :from AND :to AND t.isApproved = true")
    List<Transaction> findApprovedInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.transactionType = :type
              AND t.isApproved = true
              AND (:reportId IS NULL OR t.reportId = :reportId)
              AND (:from IS NULL OR t.transactionDate >= :from)
              AND (:to IS NULL OR t.transactionDate <= :to)
            """)
    BigDecimal sumApprovedByTypeInRange(@Param("type") String type,
                                        @Param("reportId") Long reportId,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM Transaction t
            WHERE t.transactionType = :type
              AND t.reportId = :reportId
              AND t.isApproved = true
            """)
    BigDecimal sumApprovedByTypeForReport(@Param("type") String type, @Param("reportId") Long reportId);

    @Query(value = """
            SELECT COALESCE(SUM(summary.total_amount), 0)
            FROM dbo.vw_FinanceSummary summary
            WHERE summary.transaction_type = :type
              AND (:reportId IS NULL OR summary.report_id = :reportId)
              AND summary.transaction_day >= :fromDate
              AND summary.transaction_day <= :toDate
            """, nativeQuery = true)
    BigDecimal sumApprovedByTypeFromSummary(@Param("type") String type,
                                            @Param("reportId") Long reportId,
                                            @Param("fromDate") LocalDate fromDate,
                                            @Param("toDate") LocalDate toDate);
}
