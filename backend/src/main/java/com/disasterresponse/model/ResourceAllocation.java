package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Resource allocation request and dispatch record — UC-11 to UC-13.
 * Status flow: PENDING → APPROVED → DISPATCHED
 * DB trigger deducts inventory on status change to DISPATCHED.
 */
@Entity
@Table(name = "ResourceAllocations")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ResourceAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "allocation_id")
    private Long allocationId;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId; // FK → Resources

    @Column(name = "report_id", nullable = false)
    private Long reportId; // FK → EmergencyReports

    @Column(name = "quantity_dispatched")
    private int quantityDispatched;

    @Column(name = "quantity_consumed")
    private int quantityConsumed;

    @Column(nullable = false, length = 50)
    private String status = "PENDING"; // PENDING | APPROVED | DISPATCHED

    @Column(name = "requested_by")
    private Long requestedBy; // FK → Users

    @Column(name = "approved_by")
    private Long approvedBy; // FK → Users

    @Column(name = "requested_at")
    private LocalDateTime requestedAt;

    @PrePersist
    protected void onCreate() { this.requestedAt = LocalDateTime.now(); }
}
