package com.disasterresponse.service;

import com.disasterresponse.model.RescueTeam;
import com.disasterresponse.model.TeamAssignment;
import com.disasterresponse.repository.TeamAssignmentRepository;
import com.disasterresponse.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * UC-07: getTeams()                — list teams with optional filters
 * UC-08: requestTeamAssignment()   — validate available, insert assignment, DB trigger updates status
 * UC-09: updateTeamStatus()        — validate transition, update, DB trigger resets to AVAILABLE on COMPLETED
 */
@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamAssignmentRepository assignmentRepository;
    private final ApprovalService approvalService;
    private final AuditService auditService;

    public List<RescueTeam> getTeams(String type, String status) {
        // TODO: filter by type and/or status
        throw new UnsupportedOperationException("getTeams() not yet implemented");
    }

    @Transactional
    public TeamAssignment requestTeamAssignment(Long teamId, Long reportId, Long operatorId) {
        // TODO:
        // 1. Fetch team, validate status == AVAILABLE
        // 2. approvalService.createApprovalRequest("TEAM_DEPLOYMENT", teamId, operatorId)
        // 3. Insert TeamAssignment (DB trigger fires: team status → ASSIGNED)
        // 4. Log action
        throw new UnsupportedOperationException("requestTeamAssignment() not yet implemented");
    }

    @Transactional
    public RescueTeam updateTeamStatus(Long teamId, String newStatus, Long userId) {
        // TODO:
        // 1. Fetch team, validateTransition
        // 2. If COMPLETED: update assignment.completedAt, status = COMPLETED
        //    (DB trigger resets team to AVAILABLE)
        // 3. Log action
        throw new UnsupportedOperationException("updateTeamStatus() not yet implemented");
    }
}
