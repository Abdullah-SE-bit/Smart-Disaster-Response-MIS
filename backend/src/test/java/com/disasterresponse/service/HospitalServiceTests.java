package com.disasterresponse.service;

import com.disasterresponse.dto.request.AdmitPatientRequest;
import com.disasterresponse.dto.response.HospitalCapacityResponse;
import com.disasterresponse.dto.response.PatientAdmissionResponse;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.Hospital;
import com.disasterresponse.model.PatientAdmission;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.HospitalRepository;
import com.disasterresponse.repository.PatientAdmissionRepository;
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
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HospitalServiceTests {

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private PatientAdmissionRepository admissionRepository;

    @Mock
    private EmergencyRepository emergencyRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private HospitalService hospitalService;

    @Test
    void getAllHospitalsComputesCapacityFlagsAndCounts() {
        Hospital hospital = Hospital.builder()
                .hospitalId(5L)
                .name("City Hospital")
                .location("Rawalpindi")
                .totalBeds(10)
                .availableBeds(0)
                .build();
        PatientAdmission admission = PatientAdmission.builder()
                .admissionId(1L)
                .hospitalId(5L)
                .reportId(9L)
                .isCritical(true)
                .status("ADMITTED")
                .build();

        when(hospitalRepository.findAll()).thenReturn(List.of(hospital));
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of(admission));

        List<HospitalCapacityResponse> responses = hospitalService.getAllHospitals(null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).isFullCapacity()).isTrue();
        assertThat(responses.get(0).getCriticalCaseCount()).isEqualTo(1);
        assertThat(responses.get(0).getOccupancyRate()).isEqualTo(100.0);
    }

    @Test
    void admitPatientCreatesAdmissionAndDecrementsBedCount() {
        AdmitPatientRequest request = new AdmitPatientRequest();
        request.setHospitalId(2L);
        request.setReportId(3L);
        request.setCritical(true);

        Hospital hospital = Hospital.builder()
                .hospitalId(2L)
                .name("Regional Hospital")
                .location("Islamabad")
                .totalBeds(20)
                .availableBeds(5)
                .build();
        EmergencyReport report = EmergencyReport.builder()
                .reportId(3L)
                .location("Flood zone")
                .status("ACTIVE")
                .build();
        PatientAdmission admission = PatientAdmission.builder()
                .admissionId(71L)
                .hospitalId(2L)
                .reportId(3L)
                .isCritical(true)
                .status("ADMITTED")
                .admittedAt(LocalDateTime.of(2026, 5, 3, 13, 0))
                .build();
        Hospital updatedHospital = Hospital.builder()
                .hospitalId(2L)
                .name("Regional Hospital")
                .location("Islamabad")
                .totalBeds(20)
                .availableBeds(4)
                .build();

        when(hospitalRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(hospital));
        when(emergencyRepository.findById(3L)).thenReturn(Optional.of(report));
        when(admissionRepository.save(any(PatientAdmission.class))).thenReturn(admission);
        when(hospitalRepository.decrementBed(2L)).thenReturn(1);
        when(hospitalRepository.findById(2L)).thenReturn(Optional.of(updatedHospital));

        PatientAdmissionResponse response = hospitalService.admitPatient(request, 6L);

        assertThat(response.getAdmissionId()).isEqualTo(71L);
        assertThat(response.getHospitalName()).isEqualTo("Regional Hospital");
        assertThat(response.isCritical()).isTrue();
        verify(auditService).logAction(6L, "ADMIT_PATIENT", "PatientAdmissions", 71L);
    }

    @Test
    void dischargePatientMarksAdmissionDischargedAndFreesBed() {
        PatientAdmission admission = PatientAdmission.builder()
                .admissionId(88L)
                .hospitalId(4L)
                .reportId(13L)
                .isCritical(false)
                .status("ADMITTED")
                .admittedAt(LocalDateTime.of(2026, 5, 3, 9, 0))
                .build();
        Hospital hospital = Hospital.builder()
                .hospitalId(4L)
                .name("North Medical")
                .location("Abbottabad")
                .totalBeds(18)
                .availableBeds(7)
                .build();
        EmergencyReport report = EmergencyReport.builder()
                .reportId(13L)
                .location("Hill station")
                .status("ACTIVE")
                .build();

        when(admissionRepository.findById(88L)).thenReturn(
                Optional.of(admission),
                Optional.of(PatientAdmission.builder()
                        .admissionId(88L)
                        .hospitalId(4L)
                        .reportId(13L)
                        .isCritical(false)
                        .status("DISCHARGED")
                        .admittedAt(LocalDateTime.of(2026, 5, 3, 9, 0))
                        .dischargedAt(LocalDateTime.of(2026, 5, 3, 12, 0))
                        .build())
        );
        when(admissionRepository.markDischargedIfAdmitted(org.mockito.ArgumentMatchers.eq(88L), any(LocalDateTime.class))).thenReturn(1);
        when(hospitalRepository.findById(4L)).thenReturn(Optional.of(hospital));
        when(emergencyRepository.findById(13L)).thenReturn(Optional.of(report));

        PatientAdmissionResponse response = hospitalService.dischargePatient(88L, 11L);

        assertThat(response.getStatus()).isEqualTo("DISCHARGED");
        assertThat(response.getDischargedAt()).isNotNull();
        verify(hospitalRepository).incrementBed(4L);
        verify(auditService).logAction(11L, "DISCHARGE_PATIENT", "PatientAdmissions", 88L);
    }
}
