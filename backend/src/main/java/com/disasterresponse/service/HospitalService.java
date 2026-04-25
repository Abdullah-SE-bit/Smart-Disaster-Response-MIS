package com.disasterresponse.service;

import com.disasterresponse.dto.request.AdmitPatientRequest;
import com.disasterresponse.exception.InsufficientStockException;
import com.disasterresponse.model.Hospital;
import com.disasterresponse.model.PatientAdmission;
import com.disasterresponse.repository.HospitalRepository;
import com.disasterresponse.repository.PatientAdmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * UC-15: getAllHospitals()  — list with occupancy rates
 * UC-16: admitPatient()    — ACID: insert admission + decrement bed
 * UC-17: dischargePatient()— ACID: update status + increment bed
 */
@Service
@RequiredArgsConstructor
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final PatientAdmissionRepository admissionRepository;
    private final AuditService auditService;

    public List<Hospital> getAllHospitals(String location) {
        // TODO: filter by location if provided, sort by available_beds desc
        throw new UnsupportedOperationException("getAllHospitals() not yet implemented");
    }

    @Transactional
    public PatientAdmission admitPatient(AdmitPatientRequest request, Long userId) {
        // TODO:
        // 1. Fetch hospital WITH lock (pessimistic) — validate availableBeds > 0
        // 2. INSERT PatientAdmission
        // 3. hospitalRepository.decrementBed(hospitalId) — must return 1
        // 4. If 0 rows updated → throw (race condition — no beds left)
        // 5. Log action
        throw new UnsupportedOperationException("admitPatient() not yet implemented");
    }

    @Transactional
    public PatientAdmission dischargePatient(Long admissionId, Long userId) {
        // TODO:
        // 1. Fetch admission, validate status != DISCHARGED
        // 2. Update status → DISCHARGED
        // 3. hospitalRepository.incrementBed(hospitalId)
        // 4. Log action
        throw new UnsupportedOperationException("dischargePatient() not yet implemented");
    }
}
