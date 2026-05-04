package com.disasterresponse.controller;

import com.disasterresponse.service.ReportingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * UC-25: GET /api/reports/statistics
 * UC-26: GET /api/resources/report
 * UC-27: GET /api/analytics/response-time
 */
@RestController
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping("/api/reports/statistics")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<Object> getIncidentStatistics(
            @RequestParam(defaultValue = "MONTH") String period,
            @RequestParam(required = false) String severity) {
        return ResponseEntity.ok(reportingService.getIncidentStatistics(period, severity));
    }

    @GetMapping("/api/resources/report")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','ADMIN')")
    public ResponseEntity<Object> getResourceReport(
            @RequestParam(required = false) Long warehouseId) {
        return ResponseEntity.ok(reportingService.getResourceUtilizationReport(warehouseId));
    }

    @GetMapping("/api/analytics/response-time")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> getResponseTimeAnalytics(
            @RequestParam(required = false) String teamType) {
        return ResponseEntity.ok(reportingService.getResponseTimeAnalytics(teamType));
    }
}
