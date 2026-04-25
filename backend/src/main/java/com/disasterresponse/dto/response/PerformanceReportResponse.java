package com.disasterresponse.dto.response;

import lombok.Data;

/** UC-29 — benchmark results */
@Data
public class PerformanceReportResponse {
    private long queryWithIndexMs;
    private long queryWithoutIndexMs;
    private double indexImprovementPercent;
    private long viewLatencyMs;
    private long tableLatencyMs;
    private double viewImprovementPercent;
}
