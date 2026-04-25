package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Rescue team record — UC-07 to UC-09.
 * Status flow: AVAILABLE → ASSIGNED → BUSY → COMPLETED → AVAILABLE
 * Status transitions managed by DB trigger trg_UpdateTeamStatus
 * and trg_ResetTeamOnComplete.
 */
@Entity
@Table(name = "RescueTeams")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RescueTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "team_id")
    private Long teamId;

    @Column(name = "team_name", length = 150)
    private String teamName;

    @Column(name = "team_type", length = 50)
    private String teamType; // MEDICAL | FIRE | RESCUE

    @Column(name = "current_location", length = 255)
    private String currentLocation;

    @Column(nullable = false, length = 50)
    private String status = "AVAILABLE";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
