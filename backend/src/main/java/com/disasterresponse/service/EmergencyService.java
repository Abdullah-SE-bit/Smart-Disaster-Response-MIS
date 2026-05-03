package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateReportRequest;
import com.disasterresponse.dto.response.EmergencyReportResponse;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UC-04: createReport()     - validate, save with PENDING status, log
 * UC-05: getReports()       - filter by type/severity/status, apply role visibility
 * UC-06: updateStatus()     - validate state transition, save, log
 */
@Service
@RequiredArgsConstructor
public class EmergencyService {

    private static final Set<String> DISASTER_TYPES = Set.of("FLOOD", "EARTHQUAKE", "FIRE", "OTHER");
    private static final Set<String> SEVERITY_LEVELS = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
    private static final Set<String> REPORT_STATUSES = Set.of("PENDING", "ACTIVE", "RESOLVED");
    private static final Set<String> ACTIVE_STATUSES = Set.of("PENDING", "ACTIVE");

    private static final Map<String, String> VALID_TRANSITIONS = Map.of(
            "PENDING", "ACTIVE",
            "ACTIVE", "RESOLVED"
    );

    private final EmergencyRepository emergencyRepository;
    private final AuditService auditService;
    private final UserRepository userRepository;

    @Transactional
    public EmergencyReportResponse createReport(CreateReportRequest request, Long userId) {
        EmergencyReport savedReport = emergencyRepository.save(EmergencyReport.builder()
                .location(normalizeRequiredText(request.getLocation(), "location"))
                .disasterType(normalizeEnumValue(request.getDisasterType(), "disaster type", DISASTER_TYPES))
                .severityLevel(normalizeEnumValue(request.getSeverityLevel(), "severity level", SEVERITY_LEVELS))
                .description(normalizeOptionalText(request.getDescription()))
                .reportedAt(LocalDateTime.now())
                .status("PENDING")
                .reportedBy(userId)
                .build());

        auditService.logAction(userId, "SUBMIT_REPORT", "EmergencyReports", savedReport.getReportId());
        return mapToResponses(List.of(savedReport)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<EmergencyReportResponse> getReports(String type, String severity, String status, String role) {
        String normalizedType = normalizeOptionalEnumValue(type, "disaster type", DISASTER_TYPES);
        String normalizedSeverity = normalizeOptionalEnumValue(severity, "severity level", SEVERITY_LEVELS);
        String normalizedStatus = normalizeStatusFilter(status);
        boolean includeResolved = shouldIncludeResolved(role, normalizedStatus);

        List<EmergencyReport> reports = emergencyRepository.findByFilters(
                        normalizedType,
                        normalizedSeverity,
                        toRepositoryStatusFilter(normalizedStatus)
                ).stream()
                .filter(report -> includeResolved || ACTIVE_STATUSES.contains(report.getStatus()))
                .sorted(reportComparator())
                .toList();

        return mapToResponses(reports);
    }

    @Transactional
    public EmergencyReportResponse updateStatus(Long reportId, String newStatus, Long userId) {
        EmergencyReport report = emergencyRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency report not found"));

        String currentStatus = report.getStatus();
        String normalizedStatus = normalizeEnumValue(newStatus, "status", REPORT_STATUSES);
        validateTransition(currentStatus, normalizedStatus);

        report.setStatus(normalizedStatus);
        EmergencyReport updatedReport = emergencyRepository.save(report);
        auditService.logAction(
                userId,
                "UPDATE_STATUS",
                "EmergencyReports [" + currentStatus + " -> " + normalizedStatus + "]",
                updatedReport.getReportId()
        );

        return mapToResponses(List.of(updatedReport)).getFirst();
    }

    private void validateTransition(String current, String next) {
        if (!next.equals(VALID_TRANSITIONS.get(current))) {
            throw new InvalidTransitionException("Invalid status transition: " + current + " -> " + next);
        }
    }

    private List<EmergencyReportResponse> mapToResponses(List<EmergencyReport> reports) {
        Map<Long, String> reporterNames = resolveReporterNames(reports);

        return reports.stream()
                .map(report -> EmergencyReportResponse.builder()
                        .reportId(report.getReportId())
                        .location(report.getLocation())
                        .disasterType(report.getDisasterType())
                        .severityLevel(report.getSeverityLevel())
                        .status(report.getStatus())
                        .reportedAt(report.getReportedAt())
                        .reportedByName(reporterNames.get(report.getReportedBy()))
                        .description(report.getDescription())
                        .build())
                .toList();
    }

    private Map<Long, String> resolveReporterNames(List<EmergencyReport> reports) {
        Set<Long> reporterIds = reports.stream()
                .map(EmergencyReport::getReportedBy)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (reporterIds.isEmpty()) {
            return Map.of();
        }

        return userRepository.findAllById(reporterIds).stream()
                .collect(Collectors.toMap(
                        User::getUserId,
                        user -> StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getUsername()
                ));
    }

    private boolean shouldIncludeResolved(String role, String normalizedStatus) {
        if ("FIELD_OFFICER".equalsIgnoreCase(role)) {
            return false;
        }

        return "RESOLVED".equals(normalizedStatus) || "ALL".equals(normalizedStatus);
    }

    private String toRepositoryStatusFilter(String normalizedStatus) {
        return "ALL".equals(normalizedStatus) ? null : normalizedStatus;
    }

    private String normalizeStatusFilter(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("ALL".equals(normalized)) {
            return normalized;
        }

        if (!REPORT_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid status");
        }

        return normalized;
    }

    private String normalizeOptionalEnumValue(String value, String fieldName, Collection<String> allowedValues) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return normalizeEnumValue(value, fieldName, allowedValues);
    }

    private String normalizeEnumValue(String value, String fieldName, Collection<String> allowedValues) {
        String normalized = normalizeRequiredText(value, fieldName).toUpperCase(Locale.ROOT);
        if (!allowedValues.contains(normalized)) {
            throw new IllegalArgumentException("Invalid " + fieldName);
        }
        return normalized;
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("Missing required " + fieldName);
        }
        return value.trim();
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Comparator<EmergencyReport> reportComparator() {
        return Comparator
                .comparingInt((EmergencyReport report) -> severityRank(report.getSeverityLevel()))
                .thenComparing(EmergencyReport::getReportedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(EmergencyReport::getReportId, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private int severityRank(String severity) {
        return switch (severity) {
            case "CRITICAL" -> 0;
            case "HIGH" -> 1;
            case "MEDIUM" -> 2;
            default -> 3;
        };
    }
}
