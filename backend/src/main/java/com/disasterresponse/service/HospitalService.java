package com.disasterresponse.service;

import com.disasterresponse.dto.request.AdmitPatientRequest;
import com.disasterresponse.dto.response.HospitalCapacityResponse;
import com.disasterresponse.dto.response.PatientAdmissionResponse;
import com.disasterresponse.exception.InsufficientStockException;
import com.disasterresponse.exception.InvalidTransitionException;
import com.disasterresponse.exception.ResourceNotFoundException;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.Hospital;
import com.disasterresponse.model.PatientAdmission;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.HospitalRepository;
import com.disasterresponse.repository.PatientAdmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * UC-15: getAllHospitals()   - list with occupancy rates and capacity flags
 * UC-16: admitPatient()      - ACID: insert admission + decrement bed
 * UC-17: dischargePatient()  - ACID: update status + increment bed
 */
@Service
@RequiredArgsConstructor
public class HospitalService {

    private static final Set<String> ADMISSION_STATUSES = Set.of("ADMITTED", "DISCHARGED");

    private final HospitalRepository hospitalRepository;
    private final PatientAdmissionRepository admissionRepository;
    private final EmergencyRepository emergencyRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<HospitalCapacityResponse> getAllHospitals(String location) {
        List<Hospital> hospitals = StringUtils.hasText(location)
                ? hospitalRepository.findByLocationContainingIgnoreCase(location.trim())
                : hospitalRepository.findAll();

        Map<Long, List<PatientAdmission>> admissionsByHospitalId = admissionRepository.findByStatus("ADMITTED").stream()
                .collect(Collectors.groupingBy(PatientAdmission::getHospitalId));

        return hospitals.stream()
                .sorted(Comparator.comparingInt(Hospital::getAvailableBeds).reversed()
                        .thenComparing(Hospital::getName, Comparator.nullsLast(String::compareTo)))
                .map(hospital -> toHospitalResponse(hospital, admissionsByHospitalId.getOrDefault(hospital.getHospitalId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PatientAdmissionResponse> getAdmissions(Long hospitalId, String status) {
        String normalizedStatus = normalizeOptionalAdmissionStatus(status);

        if (hospitalId != null && !hospitalRepository.existsById(hospitalId)) {
            throw new ResourceNotFoundException("Hospital not found");
        }

        List<PatientAdmission> admissions;
        if (hospitalId != null && normalizedStatus != null) {
            admissions = admissionRepository.findByHospitalIdAndStatus(hospitalId, normalizedStatus);
        } else if (hospitalId != null) {
            admissions = admissionRepository.findByHospitalId(hospitalId);
        } else if (normalizedStatus != null) {
            admissions = admissionRepository.findByStatus(normalizedStatus);
        } else {
            admissions = admissionRepository.findAll();
        }

        Map<Long, Hospital> hospitalsById = hospitalRepository.findAllById(extractHospitalIds(admissions)).stream()
                .collect(Collectors.toMap(Hospital::getHospitalId, Function.identity()));
        Map<Long, EmergencyReport> reportsById = emergencyRepository.findAllById(extractReportIds(admissions)).stream()
                .collect(Collectors.toMap(EmergencyReport::getReportId, Function.identity()));

        return admissions.stream()
                .sorted(Comparator.comparing(PatientAdmission::getAdmittedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(admission -> toAdmissionResponse(admission, hospitalsById.get(admission.getHospitalId()), reportsById.get(admission.getReportId())))
                .toList();
    }

    @Transactional
    public PatientAdmissionResponse admitPatient(AdmitPatientRequest request, Long userId) {
        Hospital hospital = hospitalRepository.findByIdForUpdate(request.getHospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        EmergencyReport report = emergencyRepository.findById(request.getReportId())
                .orElseThrow(() -> new ResourceNotFoundException("Emergency report not found"));

        if (!"ACTIVE".equals(report.getStatus())) {
            throw new IllegalArgumentException("Patients can only be admitted against active emergency reports");
        }

        if (hospital.getAvailableBeds() <= 0) {
            throw new InsufficientStockException("Selected hospital is already at full capacity");
        }

        PatientAdmission admission = admissionRepository.save(PatientAdmission.builder()
                .hospitalId(hospital.getHospitalId())
                .reportId(report.getReportId())
                .isCritical(request.isCritical())
                .status("ADMITTED")
                .admittedAt(LocalDateTime.now())
                .build());

        int rowsUpdated = hospitalRepository.decrementBed(hospital.getHospitalId());
        if (rowsUpdated != 1) {
            throw new InsufficientStockException("Selected hospital no longer has an available bed");
        }

        auditService.logAction(userId, "ADMIT_PATIENT", "PatientAdmissions", admission.getAdmissionId());

        Hospital updatedHospital = hospitalRepository.findById(hospital.getHospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        return toAdmissionResponse(admission, updatedHospital, report);
    }

    @Transactional
    public PatientAdmissionResponse dischargePatient(Long admissionId, Long userId) {
        PatientAdmission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient admission not found"));

        LocalDateTime dischargedAt = LocalDateTime.now();
        int rowsUpdated = admissionRepository.markDischargedIfAdmitted(admissionId, dischargedAt);
        if (rowsUpdated != 1) {
            throw new InvalidTransitionException("Patient admission has already been discharged");
        }

        hospitalRepository.incrementBed(admission.getHospitalId());
        auditService.logAction(userId, "DISCHARGE_PATIENT", "PatientAdmissions", admissionId);

        PatientAdmission updatedAdmission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient admission not found"));
        Hospital hospital = hospitalRepository.findById(updatedAdmission.getHospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        EmergencyReport report = emergencyRepository.findById(updatedAdmission.getReportId())
                .orElseThrow(() -> new ResourceNotFoundException("Emergency report not found"));

        return toAdmissionResponse(updatedAdmission, hospital, report);
    }

    private HospitalCapacityResponse toHospitalResponse(Hospital hospital, List<PatientAdmission> activeAdmissions) {
        int occupiedBeds = Math.max(0, hospital.getTotalBeds() - hospital.getAvailableBeds());
        double occupancyRate = hospital.getTotalBeds() == 0
                ? 0.0
                : ((double) occupiedBeds / (double) hospital.getTotalBeds()) * 100.0;
        boolean fullCapacity = hospital.getAvailableBeds() == 0;
        boolean lowAvailability = !fullCapacity && hospital.getAvailableBeds() <= Math.max(1, (int) Math.ceil(hospital.getTotalBeds() * 0.2));
        int criticalCaseCount = (int) activeAdmissions.stream().filter(PatientAdmission::isCritical).count();

        return HospitalCapacityResponse.builder()
                .hospitalId(hospital.getHospitalId())
                .name(hospital.getName())
                .location(hospital.getLocation())
                .totalBeds(hospital.getTotalBeds())
                .availableBeds(hospital.getAvailableBeds())
                .occupiedBeds(occupiedBeds)
                .occupancyRate(Math.round(occupancyRate * 100.0) / 100.0)
                .fullCapacity(fullCapacity)
                .lowAvailability(lowAvailability)
                .activeAdmissionsCount(activeAdmissions.size())
                .criticalCaseCount(criticalCaseCount)
                .build();
    }

    private PatientAdmissionResponse toAdmissionResponse(PatientAdmission admission, Hospital hospital, EmergencyReport report) {
        return PatientAdmissionResponse.builder()
                .admissionId(admission.getAdmissionId())
                .hospitalId(admission.getHospitalId())
                .hospitalName(hospital == null ? null : hospital.getName())
                .reportId(admission.getReportId())
                .reportLocation(report == null ? null : report.getLocation())
                .critical(admission.isCritical())
                .status(admission.getStatus())
                .admittedAt(admission.getAdmittedAt())
                .dischargedAt(admission.getDischargedAt())
                .build();
    }

    private Set<Long> extractHospitalIds(List<PatientAdmission> admissions) {
        return admissions.stream()
                .map(PatientAdmission::getHospitalId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> extractReportIds(List<PatientAdmission> admissions) {
        return admissions.stream()
                .map(PatientAdmission::getReportId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String normalizeOptionalAdmissionStatus(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ADMISSION_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid admission status");
        }
        return normalized;
    }
}
