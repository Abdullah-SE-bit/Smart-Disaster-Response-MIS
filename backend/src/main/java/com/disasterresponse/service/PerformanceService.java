package com.disasterresponse.service;

import com.disasterresponse.dto.response.PerformanceReportResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PerformanceService {

    private final EntityManager entityManager;

    private volatile PerformanceReportResponse lastBenchmark;

    @Transactional(readOnly = true)
    public synchronized PerformanceReportResponse getLatestBenchmark() {
        if (lastBenchmark == null) {
            lastBenchmark = executeBenchmark();
        }
        return lastBenchmark;
    }

    @Transactional(readOnly = true)
    public synchronized PerformanceReportResponse runPerformanceBenchmarks() {
        lastBenchmark = executeBenchmark();
        return lastBenchmark;
    }

    private PerformanceReportResponse executeBenchmark() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("disasterType", "FLOOD");

        enableStatisticsTime();
        try {
            long withoutIndexMs = measureQuery("""
                    SELECT report_id
                    FROM dbo.EmergencyReports WITH (INDEX(0))
                    WHERE disaster_type = :disasterType
                    """, params);
            long withIndexMs = measureQuery("""
                    SELECT report_id
                    FROM dbo.EmergencyReports WITH (INDEX(IX_EmergencyReports_Type_Severity_Status))
                    WHERE disaster_type = :disasterType
                    """, params);
            long viewLatencyMs = measureQuery("""
                    SELECT report_id
                    FROM dbo.vw_ActiveEmergencies
                    WHERE disaster_type = :disasterType
                    """, params);
            long tableLatencyMs = measureQuery("""
                    SELECT report_id
                    FROM dbo.EmergencyReports
                    WHERE disaster_type = :disasterType
                      AND status IN ('PENDING', 'ACTIVE')
                    """, params);

            PerformanceReportResponse response = new PerformanceReportResponse();
            response.setMeasuredAt(LocalDateTime.now());
            response.setQueryWithoutIndexMs(withoutIndexMs);
            response.setQueryWithIndexMs(withIndexMs);
            response.setIndexImprovementPercent(improvementPercent(withoutIndexMs, withIndexMs));
            response.setViewLatencyMs(viewLatencyMs);
            response.setTableLatencyMs(tableLatencyMs);
            response.setViewImprovementPercent(improvementPercent(tableLatencyMs, viewLatencyMs));
            return response;
        } finally {
            disableStatisticsTime();
        }
    }

    private long measureQuery(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);

        long startedAt = System.nanoTime();
        query.getResultList();
        long elapsedNanos = System.nanoTime() - startedAt;
        return Math.max(1L, Math.round(elapsedNanos / 1_000_000.0d));
    }

    private void enableStatisticsTime() {
        try {
            entityManager.createNativeQuery("SET STATISTICS TIME ON").executeUpdate();
        } catch (Exception ignored) {
            // Some environments do not allow this statement through JPA.
        }
    }

    private void disableStatisticsTime() {
        try {
            entityManager.createNativeQuery("SET STATISTICS TIME OFF").executeUpdate();
        } catch (Exception ignored) {
            // Best effort cleanup only.
        }
    }

    private double improvementPercent(long baselineMs, long candidateMs) {
        if (baselineMs <= 0L) {
            return 0.0d;
        }
        return Math.round(((baselineMs - candidateMs) * 1000.0d / baselineMs)) / 10.0d;
    }
}
