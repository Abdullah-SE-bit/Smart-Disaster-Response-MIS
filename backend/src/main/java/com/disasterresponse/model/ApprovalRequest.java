package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Approval workflow record — UC-22 to UC-24.
 * Types: RESOURCE_DISPATCH | TEAM_DEPLOYMENT | FINANCIAL
 * Status flow: PENDING → APPROVED | REJECTED
 * Immutable once reviewed — history is permanent for audit.
 */
@Entity
@Table(name = "ApprovalRequests")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Long requestId;

    @Column(name = "request_type", nullable = false, length = 100)
    private String requestType; // RESOURCE_DISPATCH | TEAM_DEPLOYMENT | FINANCIAL

    @Column(name = "reference_id")
    private Long referenceId; // ID of the resource/team/transaction being actioned

    @Column(name = "requested_by", nullable = false)
    private Long requestedBy; // FK → Users

    @Column(name = "reviewed_by")
    private Long reviewedBy; // FK → Users (null until reviewed)

    @Column(nullable = false, length = 50)
    private String status = "PENDING"; // PENDING | APPROVED | REJECTED

    @Column(name = "requested_at")
    private LocalDateTime requestedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(length = 500)
    private String remarks;

    @PrePersist
    protected void onCreate() { this.requestedAt = LocalDateTime.now(); }
}
