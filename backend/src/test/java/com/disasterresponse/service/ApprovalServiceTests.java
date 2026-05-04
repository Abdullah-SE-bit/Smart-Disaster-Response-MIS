package com.disasterresponse.service;

import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.RescueTeam;
import com.disasterresponse.model.TeamAssignment;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.TeamAssignmentRepository;
import com.disasterresponse.repository.TeamRepository;
import com.disasterresponse.repository.TransactionRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTests {

    @Mock
    private ApprovalRepository approvalRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private ResourceAllocationRepository resourceAllocationRepository;

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private TeamAssignmentRepository teamAssignmentRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private EmergencyRepository emergencyRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApprovalService approvalService;

    @Test
    void reviewRequestApprovesPendingTeamDeploymentAndExecutesAssignment() {
        ApprovalRequest approvalRequest = ApprovalRequest.builder()
                .requestId(51L)
                .requestType("TEAM_DEPLOYMENT")
                .referenceId(91L)
                .requestedBy(8L)
                .status("PENDING")
                .requestedAt(LocalDateTime.of(2026, 5, 3, 14, 0))
                .build();
        TeamAssignment assignment = TeamAssignment.builder()
                .assignmentId(91L)
                .teamId(6L)
                .reportId(14L)
                .status(null)
                .assignedAt(LocalDateTime.of(2026, 5, 3, 14, 0))
                .build();
        RescueTeam team = RescueTeam.builder()
                .teamId(6L)
                .teamName("Echo")
                .status("AVAILABLE")
                .build();

        when(approvalRepository.findByIdForUpdate(51L)).thenReturn(Optional.of(approvalRequest));
        when(teamAssignmentRepository.findByIdForUpdate(91L)).thenReturn(Optional.of(assignment));
        when(teamRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(team));
        when(teamAssignmentRepository.findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(org.mockito.ArgumentMatchers.eq(6L), any()))
                .thenReturn(Optional.empty());
        when(teamAssignmentRepository.save(any(TeamAssignment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(approvalRepository.saveAndFlush(any(ApprovalRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApprovalRequest reviewed = approvalService.reviewRequest(51L, 3L, "ADMIN", "APPROVED", "Deploy immediately");

        assertThat(reviewed.getStatus()).isEqualTo("APPROVED");
        assertThat(reviewed.getReviewedBy()).isEqualTo(3L);
        assertThat(assignment.getStatus()).isEqualTo("ASSIGNED");
        verify(auditService).logAction(3L, "ASSIGN_TEAM", "TeamAssignments", 91L);
        verify(auditService).logAction(3L, "APPROVE_REQUEST", "ApprovalRequests", 51L);
        verify(notificationService).notifyRequester(8L, "APPROVED");
    }

    @Test
    void reviewRequestRejectsAlreadyActionedTeamDeployment() {
        ApprovalRequest approvalRequest = ApprovalRequest.builder()
                .requestId(51L)
                .requestType("TEAM_DEPLOYMENT")
                .referenceId(91L)
                .requestedBy(8L)
                .status("PENDING")
                .requestedAt(LocalDateTime.of(2026, 5, 3, 14, 0))
                .build();
        TeamAssignment assignment = TeamAssignment.builder()
                .assignmentId(91L)
                .teamId(6L)
                .reportId(14L)
                .status("ASSIGNED")
                .assignedAt(LocalDateTime.of(2026, 5, 3, 14, 0))
                .build();

        when(approvalRepository.findByIdForUpdate(51L)).thenReturn(Optional.of(approvalRequest));
        when(teamAssignmentRepository.findByIdForUpdate(91L)).thenReturn(Optional.of(assignment));
        when(approvalRepository.saveAndFlush(any(ApprovalRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> approvalService.reviewRequest(51L, 3L, "ADMIN", "REJECTED", "Too late"))
                .isInstanceOf(InvalidTransitionException.class);

        verify(teamAssignmentRepository, never()).delete(any(TeamAssignment.class));
    }
}
