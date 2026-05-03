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
public class TeamResponse {
    private Long teamId;
    private String teamName;
    private String teamType;
    private String currentLocation;
    private String status;
    private Long activeAssignmentId;
    private String activeAssignmentStatus;
    private Long activeReportId;
    private String activeReportLocation;
    private LocalDateTime assignedAt;
    private LocalDateTime completedAt;
}
