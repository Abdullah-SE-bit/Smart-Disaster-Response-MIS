package com.disasterresponse.controller;

import com.disasterresponse.dto.request.AssignTeamRequest;
import com.disasterresponse.dto.request.UpdateStatusRequest;
import com.disasterresponse.dto.response.TeamAssignmentResponse;
import com.disasterresponse.dto.response.TeamResponse;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-07: GET  /api/teams
 * UC-08: POST /api/teams/assign
 * UC-09: PATCH /api/teams/{id}/status
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final SecurityContextHelper securityContextHelper;

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR','FIELD_OFFICER','ADMIN')")
    public ResponseEntity<List<TeamResponse>> getTeams(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(teamService.getTeams(type, status));
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<TeamAssignmentResponse> assignTeam(@Valid @RequestBody AssignTeamRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.requestTeamAssignment(request.getTeamId(), request.getReportId(), userId));
    }

    @GetMapping("/requests/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TeamAssignmentResponse>> getPendingTeamRequests() {
        return ResponseEntity.ok(teamService.getPendingAssignmentRequests());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('FIELD_OFFICER','OPERATOR','ADMIN')")
    public ResponseEntity<TeamResponse> updateTeamStatus(@PathVariable Long id,
                                                         @Valid @RequestBody UpdateStatusRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(teamService.updateTeamStatus(id, request.getNewStatus(), userId));
    }
}
