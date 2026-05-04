package com.disasterresponse.controller;

import com.disasterresponse.dto.response.PerformanceReportResponse;
import com.disasterresponse.service.PerformanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * UC-29: GET /api/performance/benchmark — Admin only
 */
@RestController
@RequestMapping("/api/performance")
@RequiredArgsConstructor
public class PerformanceController {

    private final PerformanceService performanceService;

    @GetMapping("/benchmark")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PerformanceReportResponse> getBenchmark() {
        return ResponseEntity.ok(performanceService.getLatestBenchmark());
    }

    @PostMapping("/benchmark")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PerformanceReportResponse> runBenchmark() {
        return ResponseEntity.ok(performanceService.runPerformanceBenchmarks());
    }
}
