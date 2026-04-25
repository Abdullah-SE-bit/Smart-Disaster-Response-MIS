package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateReportRequest;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.repository.EmergencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * UC-04: createReport()     — validate, save with PENDING status, log
 * UC-05: getReports()       — filter by type/severity/status, apply role visibility
 * UC-06: updateStatus()     — validate state transition, save, log
 */
@Service
@RequiredArgsConstructor
public class EmergencyService {

    private final EmergencyRepository emergencyRepository;
    private final AuditService auditService;

    // Allowed status transitions: PENDING → ACTIVE → RESOLVED
    private static final Map<String, String> VALID_TRANSITIONS = Map.of(
        "PENDING", "ACTIVE",
        "ACTIVE",  "RESOLVED"
    );

    public EmergencyReport createReport(CreateReportRequest request, Long userId) {
        // TODO:
        // 1. Build EmergencyReport from request (status = PENDING)
        // 2. Save to repository
        // 3. auditService.logAction(userId, "SUBMIT_REPORT", "EmergencyReports", reportId)
        // 4. Return saved report
        throw new UnsupportedOperationException("createReport() not yet implemented");
    }

    public List<EmergencyReport> getReports(String type, String severity, String status, String role) {
        // TODO:
        // 1. Call emergencyRepository.findByFilters(type, severity, status)
        // 2. If role == FIELD_OFFICER, filter out RESOLVED reports
        // 3. Return filtered list
        throw new UnsupportedOperationException("getReports() not yet implemented");
    }

    public EmergencyReport updateStatus(Long reportId, String newStatus, Long userId) {
        // TODO:
        // 1. Find report or throw ResourceNotFoundException
        // 2. validateTransition(currentStatus, newStatus)
        // 3. Update and save
        // 4. Log action
        throw new UnsupportedOperationException("updateStatus() not yet implemented");
    }

    private void validateTransition(String current, String next) {
        if (!next.equals(VALID_TRANSITIONS.get(current))) {
            throw new InvalidTransitionException("Invalid status transition: " + current + " → " + next);
        }
    }
}
