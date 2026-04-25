package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Central entity representing a disaster incident report — UC-04 to UC-06.
 * Status flow: PENDING → ACTIVE → RESOLVED
 * Indexed columns: disaster_type, severity_level, location (see SQL DDL)
 */
@Entity
@Table(name = "EmergencyReports")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class EmergencyReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long reportId;

    @Column(nullable = false, length = 255)
    private String location;

    @Column(name = "disaster_type", nullable = false, length = 100)
    private String disasterType; // FLOOD | EARTHQUAKE | FIRE | OTHER

    @Column(name = "severity_level", nullable = false, length = 50)
    private String severityLevel; // LOW | MEDIUM | HIGH | CRITICAL

    @Column(length = 1000)
    private String description;

    @Column(name = "reported_at")
    private LocalDateTime reportedAt;

    @Column(nullable = false, length = 50)
    private String status = "PENDING"; // PENDING | ACTIVE | RESOLVED

    @Column(name = "reported_by")
    private Long reportedBy; // FK → Users.user_id

    @PrePersist
    protected void onCreate() { this.reportedAt = LocalDateTime.now(); }
}
