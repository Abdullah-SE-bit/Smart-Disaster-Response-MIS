package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamAssignmentResponse {
    private Long assignmentId;
    private Long approvalId;
    private String approvalStatus;
    private Long requestedBy;
    private String requesterName;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
    private Long teamId;
    private String teamName;
    private String teamType;
    private String currentLocation;
    private String teamStatus;
    private Long reportId;
    private String reportLocation;
    private String reportStatus;
    private String assignmentStatus;
    private LocalDateTime assignedAt;
    private LocalDateTime completedAt;
}
