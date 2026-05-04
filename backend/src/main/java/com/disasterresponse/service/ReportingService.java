package com.disasterresponse.service;

import com.disasterresponse.dto.response.EmergencyReportResponse;
import com.disasterresponse.dto.response.IncidentStatisticsResponse;
import com.disasterresponse.dto.response.MetricCountResponse;
import com.disasterresponse.dto.response.ResourceInventoryResponse;
import com.disasterresponse.dto.response.ResourceUtilizationReportResponse;
import com.disasterresponse.dto.response.ResponseTimeAnalyticsResponse;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportingService {

    private static final Set<String> PERIODS = Set.of("WEEK", "MONTH", "QUARTER", "YEAR", "ALL");
    private static final Set<String> TEAM_TYPES = Set.of("MEDICAL", "FIRE", "RESCUE");

    private final EntityManager entityManager;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public IncidentStatisticsResponse getIncidentStatistics(String period, String severity) {
        DateRange range = resolvePeriod(period);
        String normalizedSeverity = normalizeOptionalSeverity(severity);

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("from", Timestamp.valueOf(range.from()));
        params.put("to", Timestamp.valueOf(range.to()));

        List<MetricCountResponse> typeBreakdown = queryCountRows("""
                SELECT disaster_type, COUNT(*)
                FROM dbo.vw_ActiveEmergencies
                WHERE reported_at BETWEEN :from AND :to
                GROUP BY disaster_type
                ORDER BY COUNT(*) DESC, disaster_type
                """, params);
        List<MetricCountResponse> severityBreakdown = queryCountRows("""
                SELECT severity_level, COUNT(*)
                FROM dbo.EmergencyReports
                WHERE reported_at BETWEEN :from AND :to
                GROUP BY severity_level
                ORDER BY CASE severity_level
                    WHEN 'CRITICAL' THEN 1
                    WHEN 'HIGH' THEN 2
                    WHEN 'MEDIUM' THEN 3
                    ELSE 4
                END
                """, params);
        List<MetricCountResponse> locationBreakdown = queryCountRows("""
                SELECT TOP 10 location, COUNT(*)
                FROM dbo.EmergencyReports
                WHERE reported_at BETWEEN :from AND :to
                GROUP BY location
                ORDER BY COUNT(*) DESC, location
                """, params);

        long totalReports = severityBreakdown.stream().mapToLong(MetricCountResponse::getCount).sum();
        long activeReports = queryForLong("""
                SELECT COUNT(*)
                FROM dbo.vw_ActiveEmergencies
                WHERE reported_at BETWEEN :from AND :to
                """, params);
        long criticalReports = severityBreakdown.stream()
                .filter(item -> "CRITICAL".equalsIgnoreCase(item.getLabel()))
                .mapToLong(MetricCountResponse::getCount)
                .sum();

        List<EmergencyReportResponse> detailReports = loadDetailReports(range, normalizedSeverity);

        return IncidentStatisticsResponse.builder()
                .period(normalizePeriod(period))
                .from(range.from())
                .to(range.to())
                .totalReports(totalReports)
                .activeReports(activeReports)
                .criticalReports(criticalReports)
                .typeBreakdown(typeBreakdown)
                .severityBreakdown(severityBreakdown)
                .locationBreakdown(locationBreakdown)
                .detailReports(detailReports)
                .build();
    }

    @Transactional(readOnly = true)
    public ResourceUtilizationReportResponse getResourceUtilizationReport(Long warehouseId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("warehouseId", warehouseId);

        List<ResourceUtilizationReportResponse.UtilizationItem> utilization = queryRows("""
                SELECT r.resource_type,
                       COALESCE(SUM(a.quantity_dispatched), 0) AS dispatched_total,
                       COALESCE(SUM(a.quantity_consumed), 0) AS consumed_total
                FROM dbo.ResourceAllocations AS a
                INNER JOIN dbo.Resources AS r
                    ON r.resource_id = a.resource_id
                WHERE a.status = 'DISPATCHED'
                  AND (:warehouseId IS NULL OR r.warehouse_id = :warehouseId)
                GROUP BY r.resource_type
                ORDER BY r.resource_type
                """, params).stream()
                .map(row -> {
                    long dispatched = toLong(row[1]);
                    long consumed = toLong(row[2]);
                    return ResourceUtilizationReportResponse.UtilizationItem.builder()
                            .resourceType(asString(row[0]))
                            .dispatched(dispatched)
                            .consumed(consumed)
                            .surplus(Math.max(dispatched - consumed, 0))
                            .build();
                })
                .toList();

        List<ResourceInventoryResponse> lowStockAlerts = queryRows("""
                SELECT l.resource_id,
                       l.resource_type,
                       l.quantity,
                       l.threshold_level,
                       l.warehouse_id,
                       w.name
                FROM dbo.vw_LowStockResources AS l
                INNER JOIN dbo.Warehouses AS w
                    ON w.warehouse_id = l.warehouse_id
                WHERE (:warehouseId IS NULL OR l.warehouse_id = :warehouseId)
                ORDER BY w.name, l.resource_type
                """, params).stream()
                .map(row -> {
                    ResourceInventoryResponse response = new ResourceInventoryResponse();
                    response.setResourceId(toLong(row[0]));
                    response.setResourceType(asString(row[1]));
                    response.setQuantity(toLong(row[2]).intValue());
                    response.setThresholdLevel(toLong(row[3]).intValue());
                    response.setWarehouseId(toLong(row[4]));
                    response.setWarehouseName(asString(row[5]));
                    response.setLowStock(true);
                    return response;
                })
                .toList();

        return ResourceUtilizationReportResponse.builder()
                .generatedAt(LocalDateTime.now())
                .warehouseId(warehouseId)
                .totalDispatched(utilization.stream().mapToLong(ResourceUtilizationReportResponse.UtilizationItem::getDispatched).sum())
                .totalConsumed(utilization.stream().mapToLong(ResourceUtilizationReportResponse.UtilizationItem::getConsumed).sum())
                .totalSurplus(utilization.stream().mapToLong(ResourceUtilizationReportResponse.UtilizationItem::getSurplus).sum())
                .utilization(utilization)
                .lowStockAlerts(lowStockAlerts)
                .build();
    }

    @Transactional(readOnly = true)
    public ResponseTimeAnalyticsResponse getResponseTimeAnalytics(String teamType) {
        String normalizedTeamType = normalizeOptionalTeamType(teamType);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("teamType", normalizedTeamType);

        List<Object[]> detailRows = queryRows("""
                SELECT er.report_id,
                       er.location,
                       er.reported_at,
                       ta.assigned_at,
                       ta.completed_at,
                       rt.team_id,
                       rt.team_name,
                       rt.team_type,
                       ABS(DATEDIFF(minute, er.reported_at, ta.assigned_at)) AS time_to_assign,
                       ABS(DATEDIFF(minute, er.reported_at, ta.completed_at)) AS total_response
                FROM dbo.EmergencyReports AS er
                INNER JOIN dbo.TeamAssignments AS ta
                    ON ta.report_id = er.report_id
                INNER JOIN dbo.RescueTeams AS rt
                    ON rt.team_id = ta.team_id
                WHERE ta.assigned_at IS NOT NULL
                  AND ta.completed_at IS NOT NULL
                  AND ta.status = 'COMPLETED'
                  AND (:teamType IS NULL OR rt.team_type = :teamType)
                ORDER BY ABS(DATEDIFF(minute, er.reported_at, ta.completed_at)) DESC, ta.completed_at DESC
                """, params);

        List<ResponseTimeAnalyticsResponse.Bottleneck> bottlenecks = detailRows.stream()
                .limit(5)
                .map(row -> ResponseTimeAnalyticsResponse.Bottleneck.builder()
                        .reportId(toLong(row[0]))
                        .reportLocation(asString(row[1]))
                        .reportedAt(toLocalDateTime(row[2]))
                        .assignedAt(toLocalDateTime(row[3]))
                        .completedAt(toLocalDateTime(row[4]))
                        .teamId(toLong(row[5]))
                        .teamName(asString(row[6]))
                        .teamType(asString(row[7]))
                        .timeToAssignMinutes(toLong(row[8]))
                        .totalResponseMinutes(toLong(row[9]))
                        .build())
                .toList();

        long resolvedIncidentCount = detailRows.size();
        long minAssignMinutes = detailRows.stream().mapToLong(row -> toLong(row[8])).min().orElse(0);
        long maxAssignMinutes = detailRows.stream().mapToLong(row -> toLong(row[8])).max().orElse(0);
        long minResponseMinutes = detailRows.stream().mapToLong(row -> toLong(row[9])).min().orElse(0);
        long maxResponseMinutes = detailRows.stream().mapToLong(row -> toLong(row[9])).max().orElse(0);
        double avgAssignMinutes = round(detailRows.stream().mapToLong(row -> toLong(row[8])).average().orElse(0));
        double avgResponseMinutes = round(detailRows.stream().mapToLong(row -> toLong(row[9])).average().orElse(0));

        List<ResponseTimeAnalyticsResponse.TrendPoint> trend = queryRows("""
                SELECT CAST(ta.completed_at AS DATE) AS completed_day,
                       AVG(CAST(ABS(DATEDIFF(minute, er.reported_at, ta.assigned_at)) AS FLOAT)) AS avg_assign_minutes,
                       AVG(CAST(ABS(DATEDIFF(minute, er.reported_at, ta.completed_at)) AS FLOAT)) AS avg_response_minutes
                FROM dbo.EmergencyReports AS er
                INNER JOIN dbo.TeamAssignments AS ta
                    ON ta.report_id = er.report_id
                INNER JOIN dbo.RescueTeams AS rt
                    ON rt.team_id = ta.team_id
                WHERE ta.assigned_at IS NOT NULL
                  AND ta.completed_at IS NOT NULL
                  AND ta.status = 'COMPLETED'
                  AND (:teamType IS NULL OR rt.team_type = :teamType)
                GROUP BY CAST(ta.completed_at AS DATE)
                ORDER BY completed_day
                """, params).stream()
                .map(row -> ResponseTimeAnalyticsResponse.TrendPoint.builder()
                        .day(toLocalDate(row[0]))
                        .avgAssignMinutes(round(toDouble(row[1])))
                        .avgResponseMinutes(round(toDouble(row[2])))
                        .build())
                .toList();

        return ResponseTimeAnalyticsResponse.builder()
                .teamType(normalizedTeamType)
                .resolvedIncidentCount(resolvedIncidentCount)
                .avgAssignMinutes(avgAssignMinutes)
                .avgResponseMinutes(avgResponseMinutes)
                .minAssignMinutes(minAssignMinutes)
                .maxAssignMinutes(maxAssignMinutes)
                .minResponseMinutes(minResponseMinutes)
                .maxResponseMinutes(maxResponseMinutes)
                .trend(trend)
                .bottlenecks(bottlenecks)
                .build();
    }

    private List<EmergencyReportResponse> loadDetailReports(DateRange range, String severity) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("from", Timestamp.valueOf(range.from()));
        params.put("to", Timestamp.valueOf(range.to()));
        params.put("severity", severity);

        List<Object[]> rows = queryRows("""
                SELECT report_id,
                       location,
                       disaster_type,
                       severity_level,
                       description,
                       reported_at,
                       status,
                       reported_by
                FROM dbo.EmergencyReports
                WHERE reported_at BETWEEN :from AND :to
                  AND (:severity IS NULL OR severity_level = :severity)
                ORDER BY reported_at DESC
                """, params, 25);

        Set<Long> reporterIds = rows.stream()
                .map(row -> toLong(row[7]))
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, String> reporterNames = userRepository.findAllById(reporterIds).stream()
                .collect(Collectors.toMap(
                        User::getUserId,
                        user -> StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getUsername()
                ));

        return rows.stream()
                .map(row -> EmergencyReportResponse.builder()
                        .reportId(toLong(row[0]))
                        .location(asString(row[1]))
                        .disasterType(asString(row[2]))
                        .severityLevel(asString(row[3]))
                        .description(asString(row[4]))
                        .reportedAt(toLocalDateTime(row[5]))
                        .status(asString(row[6]))
                        .reportedByName(reporterNames.get(toLong(row[7])))
                        .build())
                .toList();
    }

    private List<MetricCountResponse> queryCountRows(String sql, Map<String, Object> params) {
        return queryRows(sql, params).stream()
                .map(row -> MetricCountResponse.builder()
                        .label(asString(row[0]))
                        .count(toLong(row[1]))
                        .build())
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<Object[]> queryRows(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        return query.getResultList();
    }

    @SuppressWarnings("unchecked")
    private List<Object[]> queryRows(String sql, Map<String, Object> params, int maxResults) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        query.setMaxResults(maxResults);
        return query.getResultList();
    }

    private long queryForLong(String sql, Map<String, Object> params) {
        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        Object result = query.getSingleResult();
        return toLong(result);
    }

    private String normalizePeriod(String period) {
        String normalized = StringUtils.hasText(period) ? period.trim().toUpperCase(Locale.ROOT) : "MONTH";
        if (!PERIODS.contains(normalized)) {
            throw new IllegalArgumentException("Invalid period filter");
        }
        return normalized;
    }

    private String normalizeOptionalSeverity(String severity) {
        if (!StringUtils.hasText(severity)) {
            return null;
        }

        String normalized = severity.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL").contains(normalized)) {
            throw new IllegalArgumentException("Invalid severity filter");
        }
        return normalized;
    }

    private String normalizeOptionalTeamType(String teamType) {
        if (!StringUtils.hasText(teamType)) {
            return null;
        }

        String normalized = teamType.trim().toUpperCase(Locale.ROOT);
        if (!TEAM_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid team type filter");
        }
        return normalized;
    }

    private DateRange resolvePeriod(String period) {
        String normalized = normalizePeriod(period);
        LocalDateTime now = LocalDateTime.now();
        return switch (normalized) {
            case "WEEK" -> new DateRange(now.minusDays(7).withHour(0).withMinute(0).withSecond(0).withNano(0), now);
            case "MONTH" -> new DateRange(now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0), now);
            case "QUARTER" -> {
                int quarterStartMonth = ((now.getMonthValue() - 1) / 3) * 3 + 1;
                yield new DateRange(now.withMonth(quarterStartMonth).withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0), now);
            }
            case "YEAR" -> new DateRange(now.withDayOfYear(1).withHour(0).withMinute(0).withSecond(0).withNano(0), now);
            case "ALL" -> new DateRange(LocalDateTime.of(2000, 1, 1, 0, 0), now);
            default -> throw new IllegalArgumentException("Invalid period filter");
        };
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private double toDouble(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(String.valueOf(value));
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value));
    }

    private double round(double value) {
        return Math.round(value * 10.0d) / 10.0d;
    }

    private record DateRange(LocalDateTime from, LocalDateTime to) {}
}
