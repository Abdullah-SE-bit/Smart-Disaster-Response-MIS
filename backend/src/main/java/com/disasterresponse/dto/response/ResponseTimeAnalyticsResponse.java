package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ResponseTimeAnalyticsResponse {
    private String teamType;
    private long resolvedIncidentCount;
    private double avgAssignMinutes;
    private double avgResponseMinutes;
    private long minAssignMinutes;
    private long maxAssignMinutes;
    private long minResponseMinutes;
    private long maxResponseMinutes;
    private List<TrendPoint> trend;
    private List<Bottleneck> bottlenecks;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        private LocalDate day;
        private double avgAssignMinutes;
        private double avgResponseMinutes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Bottleneck {
        private Long reportId;
        private String reportLocation;
        private Long teamId;
        private String teamName;
        private String teamType;
        private LocalDateTime reportedAt;
        private LocalDateTime assignedAt;
        private LocalDateTime completedAt;
        private long timeToAssignMinutes;
        private long totalResponseMinutes;
    }
}
