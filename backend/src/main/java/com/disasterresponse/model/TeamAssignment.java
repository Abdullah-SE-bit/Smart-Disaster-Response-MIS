package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Junction entity between RescueTeam and EmergencyReport — UC-08, UC-09.
 * Records the full history of team deployments.
 * DB trigger fires on INSERT to set team status = ASSIGNED.
 */
@Entity
@Table(name = "TeamAssignments")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TeamAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long assignmentId;

    @Column(name = "team_id", nullable = false)
    private Long teamId; // FK → RescueTeams

    @Column(name = "report_id", nullable = false)
    private Long reportId; // FK → EmergencyReports

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(length = 50)
    private String status; // ASSIGNED | BUSY | COMPLETED

    @PrePersist
    protected void onCreate() { this.assignedAt = LocalDateTime.now(); }
}
