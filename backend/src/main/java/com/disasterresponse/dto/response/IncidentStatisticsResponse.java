package com.disasterresponse.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class IncidentStatisticsResponse {
    private String period;
    private LocalDateTime from;
    private LocalDateTime to;
    private long totalReports;
    private long activeReports;
    private long criticalReports;
    private List<MetricCountResponse> typeBreakdown;
    private List<MetricCountResponse> severityBreakdown;
    private List<MetricCountResponse> locationBreakdown;
    private List<EmergencyReportResponse> detailReports;
}
