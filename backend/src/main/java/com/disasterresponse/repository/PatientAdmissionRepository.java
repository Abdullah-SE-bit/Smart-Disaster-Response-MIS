package com.disasterresponse.repository;

import com.disasterresponse.model.PatientAdmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/** UC-16, UC-17 */
@Repository
public interface PatientAdmissionRepository extends JpaRepository<PatientAdmission, Long> {
    List<PatientAdmission> findByHospitalId(Long hospitalId);
    List<PatientAdmission> findByReportId(Long reportId);
    List<PatientAdmission> findByHospitalIdAndStatus(Long hospitalId, String status);
    List<PatientAdmission> findByStatus(String status);
    List<PatientAdmission> findByHospitalIdAndStatusIn(Long hospitalId, Collection<String> statuses);
    List<PatientAdmission> findByStatusInOrderByAdmittedAtDesc(Collection<String> statuses);
}
