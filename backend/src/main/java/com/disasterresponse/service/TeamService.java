package com.disasterresponse.service;

import com.disasterresponse.dto.response.TeamAssignmentResponse;
import com.disasterresponse.dto.response.TeamResponse;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.RescueTeam;
import com.disasterresponse.model.TeamAssignment;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.TeamAssignmentRepository;
import com.disasterresponse.repository.TeamRepository;
import com.disasterresponse.repository.UserRepository;
import jakarta.persistence.EntityManager;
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
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * UC-07: getTeams()              - list teams with optional filters
 * UC-08: requestTeamAssignment() - validate available, insert assignment, create approval, mark team assigned
 * UC-09: updateTeamStatus()      - validate transition, update assignment, reset team to AVAILABLE via trigger
 */
@Service
@RequiredArgsConstructor
public class TeamService {

    private static final Set<String> TEAM_TYPES = Set.of("MEDICAL", "FIRE", "RESCUE");
    private static final Set<String> TEAM_STATUSES = Set.of("AVAILABLE", "ASSIGNED", "BUSY", "COMPLETED");
    private static final Set<String> ACTIVE_ASSIGNMENT_STATUSES = Set.of("ASSIGNED", "BUSY");
    private static final Set<String> VALID_ASSIGNMENT_STATUSES = Set.of("ASSIGNED", "BUSY", "COMPLETED");

    private final TeamRepository teamRepository;
    private final TeamAssignmentRepository assignmentRepository;
    private final EmergencyRepository emergencyRepository;
    private final ApprovalService approvalService;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<TeamResponse> getTeams(String type, String status) {
        String normalizedType = normalizeOptionalTeamType(type);
        String normalizedStatus = normalizeOptionalTeamStatus(status);

        List<RescueTeam> teams = loadTeams(normalizedType, normalizedStatus);
        return mapTeamResponses(teams);
    }

    @Transactional
    public TeamAssignmentResponse requestTeamAssignment(Long teamId, Long reportId, Long operatorId) {
        RescueTeam team = teamRepository.findByIdForUpdate(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Rescue team not found"));
        EmergencyReport report = emergencyRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency report not found"));

        if (!"ACTIVE".equals(report.getStatus())) {
            throw new IllegalArgumentException("Teams can only be assigned to active emergency reports");
        }

        if (!"AVAILABLE".equals(team.getStatus())) {
            throw new InvalidTransitionException("Selected team is no longer available for assignment");
        }

        assignmentRepository.findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(teamId, ACTIVE_ASSIGNMENT_STATUSES)
                .ifPresent(existing -> {
                    throw new InvalidTransitionException("Selected team already has an active assignment");
                });

        assignmentRepository.findFirstByTeamIdAndStatusIsNullOrderByAssignedAtDesc(teamId)
                .ifPresent(existing -> {
                    ApprovalRequest pendingRequest = approvalRepository.findByRequestTypeAndReferenceId("TEAM_DEPLOYMENT", existing.getAssignmentId())
                            .orElse(null);
                    if (pendingRequest != null && "PENDING".equals(pendingRequest.getStatus())) {
                        throw new InvalidTransitionException("Selected team already has a pending deployment request");
                    }
                });

        TeamAssignment assignment = assignmentRepository.save(TeamAssignment.builder()
                .teamId(teamId)
                .reportId(reportId)
                .build());

        ApprovalRequest approvalRequest = approvalService.createApprovalRequest("TEAM_DEPLOYMENT", assignment.getAssignmentId(), operatorId);
        return toAssignmentResponse(assignment, approvalRequest, team, report, resolveUserNames(Set.of(operatorId)));
    }

    @Transactional
    public TeamResponse updateTeamStatus(Long teamId, String newStatus, Long userId) {
        RescueTeam team = teamRepository.findByIdForUpdate(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Rescue team not found"));
        String normalizedStatus = normalizeRequiredTeamStatus(newStatus);

        validateTransition(team.getStatus(), normalizedStatus);

        TeamAssignment assignment = assignmentRepository
                .findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(teamId, ACTIVE_ASSIGNMENT_STATUSES)
                .orElseThrow(() -> new InvalidTransitionException("No active assignment exists for this rescue team"));

        assignment.setStatus(normalizedStatus);
        if ("COMPLETED".equals(normalizedStatus)) {
            assignment.setCompletedAt(LocalDateTime.now());
        }
        assignmentRepository.save(assignment);

        team.setStatus(normalizedStatus);
        teamRepository.saveAndFlush(team);

        auditService.logAction(
                userId,
                "COMPLETED".equals(normalizedStatus) ? "TEAM_COMPLETED" : "UPDATE_TEAM_STATUS",
                "RescueTeams",
                teamId
        );

        entityManager.flush();
        entityManager.clear();

        RescueTeam refreshedTeam = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Rescue team not found"));

        return mapTeamResponses(List.of(refreshedTeam)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<TeamAssignmentResponse> getPendingAssignmentRequests() {
        List<ApprovalRequest> pendingRequests = approvalRepository
                .findByRequestTypeAndStatusOrderByRequestedAtDesc("TEAM_DEPLOYMENT", "PENDING");
        if (pendingRequests.isEmpty()) {
            return List.of();
        }

        Map<Long, TeamAssignment> assignmentsById = assignmentRepository.findAllById(
                        pendingRequests.stream()
                                .map(ApprovalRequest::getReferenceId)
                                .filter(id -> id != null && id > 0)
                                .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(TeamAssignment::getAssignmentId, Function.identity()));
        Map<Long, RescueTeam> teamsById = teamRepository.findAllById(
                        assignmentsById.values().stream()
                                .map(TeamAssignment::getTeamId)
                                .filter(id -> id != null && id > 0)
                                .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(RescueTeam::getTeamId, Function.identity()));
        Map<Long, EmergencyReport> reportsById = emergencyRepository.findAllById(
                        assignmentsById.values().stream()
                                .map(TeamAssignment::getReportId)
                                .filter(id -> id != null && id > 0)
                                .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(EmergencyReport::getReportId, Function.identity()));
        Map<Long, String> userNames = resolveUserNames(
                pendingRequests.stream()
                        .map(ApprovalRequest::getRequestedBy)
                        .filter(id -> id != null && id > 0)
                        .collect(Collectors.toCollection(LinkedHashSet::new))
        );

        return pendingRequests.stream()
                .map(request -> {
                    TeamAssignment assignment = assignmentsById.get(request.getReferenceId());
                    if (assignment == null) {
                        return null;
                    }

                    RescueTeam team = teamsById.get(assignment.getTeamId());
                    EmergencyReport report = reportsById.get(assignment.getReportId());
                    return toAssignmentResponse(assignment, request, team, report, userNames);
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private List<RescueTeam> loadTeams(String type, String status) {
        if (type != null && status != null) {
            return teamRepository.findByTeamTypeAndStatus(type, status);
        }
        if (type != null) {
            return teamRepository.findByTeamType(type);
        }
        if (status != null) {
            return teamRepository.findByStatus(status);
        }
        return teamRepository.findAll();
    }

    private List<TeamResponse> mapTeamResponses(List<RescueTeam> teams) {
        Map<Long, TeamAssignment> activeAssignmentsByTeamId = resolveActiveAssignments(teams);
        Map<Long, EmergencyReport> reportsById = emergencyRepository.findAllById(
                        activeAssignmentsByTeamId.values().stream()
                                .map(TeamAssignment::getReportId)
                                .filter(id -> id != null && id > 0)
                                .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(EmergencyReport::getReportId, Function.identity()));

        return teams.stream()
                .sorted(teamComparator())
                .map(team -> {
                    TeamAssignment activeAssignment = activeAssignmentsByTeamId.get(team.getTeamId());
                    EmergencyReport report = activeAssignment == null ? null : reportsById.get(activeAssignment.getReportId());

                    return TeamResponse.builder()
                            .teamId(team.getTeamId())
                            .teamName(team.getTeamName())
                            .teamType(team.getTeamType())
                            .currentLocation(team.getCurrentLocation())
                            .status(team.getStatus())
                            .activeAssignmentId(activeAssignment == null ? null : activeAssignment.getAssignmentId())
                            .activeAssignmentStatus(activeAssignment == null ? null : activeAssignment.getStatus())
                            .activeReportId(activeAssignment == null ? null : activeAssignment.getReportId())
                            .activeReportLocation(report == null ? null : report.getLocation())
                            .assignedAt(activeAssignment == null ? null : activeAssignment.getAssignedAt())
                            .completedAt(activeAssignment == null ? null : activeAssignment.getCompletedAt())
                            .build();
                })
                .toList();
    }

    private Map<Long, TeamAssignment> resolveActiveAssignments(List<RescueTeam> teams) {
        Set<Long> teamIds = teams.stream()
                .map(RescueTeam::getTeamId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (teamIds.isEmpty()) {
            return Map.of();
        }

        return assignmentRepository.findByStatusIn(ACTIVE_ASSIGNMENT_STATUSES).stream()
                .filter(assignment -> teamIds.contains(assignment.getTeamId()))
                .sorted(Comparator.comparing(TeamAssignment::getAssignedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toMap(
                        TeamAssignment::getTeamId,
                        Function.identity(),
                        (left, right) -> left.getAssignedAt().isAfter(right.getAssignedAt()) ? left : right
                ));
    }

    private TeamAssignmentResponse toAssignmentResponse(TeamAssignment assignment,
                                                        ApprovalRequest approvalRequest,
                                                        RescueTeam team,
                                                        EmergencyReport report,
                                                        Map<Long, String> userNames) {
        return TeamAssignmentResponse.builder()
                .assignmentId(assignment.getAssignmentId())
                .approvalId(approvalRequest.getRequestId())
                .approvalStatus(approvalRequest.getStatus())
                .requestedBy(approvalRequest.getRequestedBy())
                .requesterName(userNames.get(approvalRequest.getRequestedBy()))
                .requestedAt(approvalRequest.getRequestedAt())
                .reviewedAt(approvalRequest.getReviewedAt())
                .teamId(team.getTeamId())
                .teamName(team.getTeamName())
                .teamType(team.getTeamType())
                .currentLocation(team.getCurrentLocation())
                .teamStatus(team.getStatus())
                .reportId(report.getReportId())
                .reportLocation(report.getLocation())
                .reportStatus(report.getStatus())
                .assignmentStatus(assignment.getStatus())
                .assignedAt(assignment.getAssignedAt())
                .completedAt(assignment.getCompletedAt())
                .build();
    }

    private Map<Long, String> resolveUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }

        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(
                        User::getUserId,
                        user -> StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getUsername()
                ));
    }

    private void validateTransition(String currentStatus, String nextStatus) {
        if ("ASSIGNED".equals(currentStatus) && "BUSY".equals(nextStatus)) {
            return;
        }
        if ("BUSY".equals(currentStatus) && "COMPLETED".equals(nextStatus)) {
            return;
        }
        throw new InvalidTransitionException("Invalid team status transition: " + currentStatus + " -> " + nextStatus);
    }

    private String normalizeOptionalTeamType(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return normalizeRequiredTeamType(value);
    }

    private String normalizeRequiredTeamType(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!TEAM_TYPES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid team type");
        }
        return normalized;
    }

    private String normalizeOptionalTeamStatus(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return normalizeRequiredTeamStatus(value);
    }

    private String normalizeRequiredTeamStatus(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!TEAM_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid team status");
        }
        return normalized;
    }

    private Comparator<RescueTeam> teamComparator() {
        return Comparator
                .comparingInt((RescueTeam team) -> statusRank(team.getStatus()))
                .thenComparing(RescueTeam::getTeamType, Comparator.nullsLast(String::compareTo))
                .thenComparing(RescueTeam::getTeamName, Comparator.nullsLast(String::compareTo));
    }

    private int statusRank(String status) {
        return switch (status) {
            case "AVAILABLE" -> 0;
            case "ASSIGNED" -> 1;
            case "BUSY" -> 2;
            default -> 3;
        };
    }
}
