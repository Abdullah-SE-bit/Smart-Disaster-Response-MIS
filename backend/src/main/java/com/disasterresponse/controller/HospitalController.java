package com.disasterresponse.controller;

import com.disasterresponse.dto.request.AdmitPatientRequest;
import com.disasterresponse.dto.response.HospitalCapacityResponse;
import com.disasterresponse.dto.response.PatientAdmissionResponse;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.HospitalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-15: GET  /api/hospitals
 * UC-16: POST /api/hospitals/admit
 * UC-17: PUT  /api/hospitals/discharge/{admissionId}
 */
@RestController
@RequestMapping("/api/hospitals")
@RequiredArgsConstructor
public class HospitalController {

    private final HospitalService hospitalService;
    private final SecurityContextHelper securityContextHelper;

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<List<HospitalCapacityResponse>> getHospitals(@RequestParam(required = false) String location) {
        return ResponseEntity.ok(hospitalService.getAllHospitals(location));
    }

    @GetMapping("/admissions")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<List<PatientAdmissionResponse>> getAdmissions(
            @RequestParam(required = false) Long hospitalId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(hospitalService.getAdmissions(hospitalId, status));
    }

    @PostMapping("/admit")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<PatientAdmissionResponse> admitPatient(@Valid @RequestBody AdmitPatientRequest request) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(hospitalService.admitPatient(request, userId));
    }

    @PutMapping("/discharge/{admissionId}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<PatientAdmissionResponse> dischargePatient(@PathVariable Long admissionId) {
        Long userId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(hospitalService.dischargePatient(admissionId, userId));
    }
}
