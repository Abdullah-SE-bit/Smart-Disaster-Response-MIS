package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateReportRequest;
import com.disasterresponse.dto.response.EmergencyReportResponse;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmergencyServiceTests {

    @Mock
    private EmergencyRepository emergencyRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private EmergencyService emergencyService;

    @Test
    void createReportPersistsPendingReportAndLogsSubmission() {
        CreateReportRequest request = new CreateReportRequest();
        request.setLocation(" Sector G-10, Islamabad ");
        request.setDisasterType("flood");
        request.setSeverityLevel("critical");
        request.setDescription(" Water levels rising fast ");

        when(emergencyRepository.save(any(EmergencyReport.class))).thenAnswer(invocation -> {
            EmergencyReport report = invocation.getArgument(0);
            report.setReportId(15L);
            report.setReportedAt(LocalDateTime.of(2026, 4, 30, 10, 15));
            return report;
        });
        when(userRepository.findAllById(anyIterable()))
                .thenReturn(List.of(User.builder().userId(9L).fullName("Aisha Malik").username("amalik").build()));

        EmergencyReportResponse response = emergencyService.createReport(request, 9L);

        ArgumentCaptor<EmergencyReport> reportCaptor = ArgumentCaptor.forClass(EmergencyReport.class);
        verify(emergencyRepository).save(reportCaptor.capture());
        assertThat(reportCaptor.getValue().getLocation()).isEqualTo("Sector G-10, Islamabad");
        assertThat(reportCaptor.getValue().getDisasterType()).isEqualTo("FLOOD");
        assertThat(reportCaptor.getValue().getSeverityLevel()).isEqualTo("CRITICAL");
        assertThat(reportCaptor.getValue().getStatus()).isEqualTo("PENDING");
        assertThat(reportCaptor.getValue().getReportedBy()).isEqualTo(9L);

        assertThat(response.getReportId()).isEqualTo(15L);
        assertThat(response.getReportedByName()).isEqualTo("Aisha Malik");
        verify(auditService).logAction(9L, "SUBMIT_REPORT", "EmergencyReports", 15L);
    }

    @Test
    void getReportsHidesResolvedRecordsForFieldOfficers() {
        when(emergencyRepository.findByFilters("FLOOD", "HIGH", null)).thenReturn(List.of(
                buildReport(3L, "FLOOD", "HIGH", "RESOLVED", 2L, LocalDateTime.of(2026, 4, 30, 8, 0)),
                buildReport(2L, "FLOOD", "HIGH", "ACTIVE", 2L, LocalDateTime.of(2026, 4, 30, 9, 0)),
                buildReport(1L, "FLOOD", "HIGH", "PENDING", 1L, LocalDateTime.of(2026, 4, 30, 10, 0))
        ));
        when(userRepository.findAllById(anyIterable())).thenReturn(List.of(
                User.builder().userId(1L).fullName("Fatima Noor").username("fnoor").build(),
                User.builder().userId(2L).fullName("Hamza Khan").username("hkhan").build()
        ));

        List<EmergencyReportResponse> responses = emergencyService.getReports("flood", "high", null, "FIELD_OFFICER");

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(EmergencyReportResponse::getStatus).containsExactly("PENDING", "ACTIVE");
    }

    @Test
    void updateStatusPersistsValidTransitionAndWritesAuditContext() {
        EmergencyReport report = buildReport(22L, "FIRE", "MEDIUM", "PENDING", 4L, LocalDateTime.of(2026, 4, 30, 11, 0));

        when(emergencyRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(report));
        when(emergencyRepository.save(any(EmergencyReport.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findAllById(anyIterable()))
                .thenReturn(List.of(User.builder().userId(4L).fullName("Usman Ali").username("uali").build()));

        EmergencyReportResponse response = emergencyService.updateStatus(22L, "active", 7L);

        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        verify(auditService).logAction(7L, "UPDATE_STATUS", "EmergencyReports [PENDING -> ACTIVE]", 22L);
    }

    private EmergencyReport buildReport(Long reportId,
                                        String disasterType,
                                        String severityLevel,
                                        String status,
                                        Long reportedBy,
                                        LocalDateTime reportedAt) {
        return EmergencyReport.builder()
                .reportId(reportId)
                .location("Test Location")
                .disasterType(disasterType)
                .severityLevel(severityLevel)
                .description("Test description")
                .status(status)
                .reportedBy(reportedBy)
                .reportedAt(reportedAt)
                .build();
    }
}
