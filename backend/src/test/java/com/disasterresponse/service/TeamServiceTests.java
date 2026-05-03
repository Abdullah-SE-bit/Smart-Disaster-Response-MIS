package com.disasterresponse.service;

import com.disasterresponse.dto.response.TeamAssignmentResponse;
import com.disasterresponse.dto.response.TeamResponse;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceTests {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamAssignmentRepository assignmentRepository;

    @Mock
    private EmergencyRepository emergencyRepository;

    @Mock
    private ApprovalService approvalService;

    @Mock
    private ApprovalRepository approvalRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private TeamService teamService;

    @Test
    void getTeamsReturnsAvailableTeamsFirstWithActiveAssignmentContext() {
        RescueTeam availableTeam = RescueTeam.builder()
                .teamId(1L)
                .teamName("Alpha")
                .teamType("MEDICAL")
                .currentLocation("Islamabad")
                .status("AVAILABLE")
                .build();
        RescueTeam assignedTeam = RescueTeam.builder()
                .teamId(2L)
                .teamName("Bravo")
                .teamType("RESCUE")
                .currentLocation("Rawalpindi")
                .status("ASSIGNED")
                .build();
        TeamAssignment activeAssignment = TeamAssignment.builder()
                .assignmentId(19L)
                .teamId(2L)
                .reportId(7L)
                .status("ASSIGNED")
                .assignedAt(LocalDateTime.of(2026, 5, 3, 11, 0))
                .build();

        when(teamRepository.findAll()).thenReturn(List.of(assignedTeam, availableTeam));
        when(assignmentRepository.findByStatusIn(anyCollection())).thenReturn(List.of(activeAssignment));
        when(emergencyRepository.findAllById(anyIterable())).thenReturn(List.of(EmergencyReport.builder()
                .reportId(7L)
                .location("Site A")
                .status("ACTIVE")
                .build()));

        List<TeamResponse> responses = teamService.getTeams(null, null);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getTeamId()).isEqualTo(1L);
        assertThat(responses.get(1).getActiveAssignmentId()).isEqualTo(19L);
        assertThat(responses.get(1).getActiveReportLocation()).isEqualTo("Site A");
    }

    @Test
    void requestTeamAssignmentCreatesAssignmentApprovalAndAuditEntry() {
        RescueTeam team = RescueTeam.builder()
                .teamId(3L)
                .teamName("Charlie")
                .teamType("FIRE")
                .currentLocation("Lahore")
                .status("AVAILABLE")
                .build();
        EmergencyReport report = EmergencyReport.builder()
                .reportId(12L)
                .location("Warehouse fire")
                .status("ACTIVE")
                .build();
        TeamAssignment persistedAssignment = TeamAssignment.builder()
                .assignmentId(44L)
                .teamId(3L)
                .reportId(12L)
                .status("ASSIGNED")
                .assignedAt(LocalDateTime.of(2026, 5, 3, 12, 0))
                .build();

        when(teamRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(team));
        when(emergencyRepository.findById(12L)).thenReturn(Optional.of(report));
        when(assignmentRepository.findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(org.mockito.ArgumentMatchers.eq(3L), anyCollection()))
                .thenReturn(Optional.empty());
        when(assignmentRepository.findFirstByTeamIdAndStatusIsNullOrderByAssignedAtDesc(3L))
                .thenReturn(Optional.empty());
        when(assignmentRepository.save(any(TeamAssignment.class))).thenReturn(persistedAssignment);
        when(approvalService.createApprovalRequest("TEAM_DEPLOYMENT", 44L, 8L)).thenReturn(ApprovalRequest.builder()
                .requestId(77L)
                .requestType("TEAM_DEPLOYMENT")
                .referenceId(44L)
                .status("PENDING")
                .requestedBy(8L)
                .requestedAt(LocalDateTime.of(2026, 5, 3, 12, 0))
                .build());
        when(userRepository.findAllById(anyIterable())).thenReturn(List.of(
                User.builder().userId(8L).fullName("Ayesha Siddiqui").username("asiddiqui").build()
        ));

        TeamAssignmentResponse response = teamService.requestTeamAssignment(3L, 12L, 8L);

        assertThat(response.getAssignmentId()).isEqualTo(44L);
        assertThat(response.getApprovalId()).isEqualTo(77L);
        assertThat(response.getTeamStatus()).isEqualTo("AVAILABLE");
        assertThat(response.getApprovalStatus()).isEqualTo("PENDING");
        verify(auditService, never()).logAction(8L, "ASSIGN_TEAM", "TeamAssignments", 44L);
    }

    @Test
    void updateTeamStatusCompletesAssignmentAndReturnsAvailableTeam() {
        RescueTeam team = RescueTeam.builder()
                .teamId(9L)
                .teamName("Delta")
                .teamType("RESCUE")
                .currentLocation("Murree")
                .status("BUSY")
                .build();
        TeamAssignment assignment = TeamAssignment.builder()
                .assignmentId(91L)
                .teamId(9L)
                .reportId(21L)
                .status("BUSY")
                .assignedAt(LocalDateTime.of(2026, 5, 3, 10, 0))
                .build();
        RescueTeam refreshedTeam = RescueTeam.builder()
                .teamId(9L)
                .teamName("Delta")
                .teamType("RESCUE")
                .currentLocation("Murree")
                .status("AVAILABLE")
                .build();

        when(teamRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(team));
        when(assignmentRepository.findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(org.mockito.ArgumentMatchers.eq(9L), anyCollection()))
                .thenReturn(Optional.of(assignment));
        when(assignmentRepository.save(any(TeamAssignment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamRepository.saveAndFlush(any(RescueTeam.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamRepository.findById(9L)).thenReturn(Optional.of(refreshedTeam));
        when(assignmentRepository.findByStatusIn(anyCollection())).thenReturn(List.of());
        when(emergencyRepository.findAllById(anyIterable())).thenReturn(List.of());

        TeamResponse response = teamService.updateTeamStatus(9L, "COMPLETED", 14L);

        assertThat(response.getStatus()).isEqualTo("AVAILABLE");
        verify(auditService).logAction(14L, "TEAM_COMPLETED", "RescueTeams", 9L);
    }
}
