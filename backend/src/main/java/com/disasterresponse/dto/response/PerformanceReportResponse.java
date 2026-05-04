package com.disasterresponse.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PerformanceReportResponse {
    private LocalDateTime measuredAt;
    private long queryWithIndexMs;
    private long queryWithoutIndexMs;
    private double indexImprovementPercent;
    private long viewLatencyMs;
    private long tableLatencyMs;
    private double viewImprovementPercent;
}
