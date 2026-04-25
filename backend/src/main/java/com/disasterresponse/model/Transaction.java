package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Financial transaction — UC-18 to UC-21.
 * Types: DONATION | EXPENSE | PROCUREMENT
 * is_approved = false until reviewed by Admin (UC-20).
 * DB trigger fires on INSERT and UPDATE to write AuditLog entries.
 */
@Entity
@Table(name = "Transactions")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "transaction_type", nullable = false, length = 50)
    private String transactionType; // DONATION | EXPENSE | PROCUREMENT

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "report_id")
    private Long reportId; // FK → EmergencyReports

    @Column(length = 500)
    private String description;

    @Column(name = "recorded_by")
    private Long recordedBy; // FK → Users

    @Column(name = "transaction_date")
    private LocalDateTime transactionDate;

    @Column(name = "is_approved")
    private boolean isApproved = false;

    @PrePersist
    protected void onCreate() { this.transactionDate = LocalDateTime.now(); }
}
