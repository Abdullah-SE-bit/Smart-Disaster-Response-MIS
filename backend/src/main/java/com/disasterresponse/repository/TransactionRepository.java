package com.disasterresponse.repository;

import com.disasterresponse.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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
}
