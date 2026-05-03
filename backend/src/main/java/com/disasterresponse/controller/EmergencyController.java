package com.disasterresponse.controller;

import com.disasterresponse.dto.request.CreateReportRequest;
import com.disasterresponse.dto.request.UpdateStatusRequest;
import com.disasterresponse.dto.response.EmergencyReportResponse;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.EmergencyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-04: POST   /api/reports
 * UC-05: GET    /api/reports
 * UC-06: PATCH  /api/reports/{id}/status
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class EmergencyController {

    private final EmergencyService emergencyService;
    private final SecurityContextHelper securityContextHelper;

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<EmergencyReportResponse> submitReport(@Valid @RequestBody CreateReportRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(emergencyService.createReport(request, userId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR','FIELD_OFFICER','FINANCE_OFFICER','ADMIN')")
    public ResponseEntity<List<EmergencyReportResponse>> getReports(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status) {
        String role = securityContextHelper.getCurrentUserRole();
        return ResponseEntity.ok(emergencyService.getReports(type, severity, status, role));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OPERATOR','FIELD_OFFICER','ADMIN')")
    public ResponseEntity<EmergencyReportResponse> updateStatus(@PathVariable Long id,
                                                                @Valid @RequestBody UpdateStatusRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(emergencyService.updateStatus(id, request.getNewStatus(), userId));
    }
}
