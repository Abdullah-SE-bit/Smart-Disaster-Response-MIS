package com.disasterresponse.repository;

import com.disasterresponse.model.PatientAdmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.time.LocalDateTime;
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

    @Modifying
    @Transactional
    @Query("""
            UPDATE PatientAdmission admission
            SET admission.status = 'DISCHARGED',
                admission.dischargedAt = :dischargedAt
            WHERE admission.admissionId = :id
              AND admission.status = 'ADMITTED'
            """)
    int markDischargedIfAdmitted(@Param("id") Long admissionId,
                                 @Param("dischargedAt") LocalDateTime dischargedAt);
}
