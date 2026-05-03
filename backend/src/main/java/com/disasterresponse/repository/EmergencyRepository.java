package com.disasterresponse.repository;

import com.disasterresponse.model.EmergencyReport;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** UC-04, UC-05, UC-06 — uses idx_report_type_severity and idx_report_location */
@Repository
public interface EmergencyRepository extends JpaRepository<EmergencyReport, Long> {

    List<EmergencyReport> findByStatus(String status);

    List<EmergencyReport> findByDisasterTypeAndSeverityLevel(String disasterType, String severityLevel);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM EmergencyReport r WHERE r.reportId = :id")
    Optional<EmergencyReport> findByIdForUpdate(@Param("id") Long reportId);

    @Query("SELECT r FROM EmergencyReport r WHERE " +
           "(:type IS NULL OR r.disasterType = :type) AND " +
           "(:severity IS NULL OR r.severityLevel = :severity) AND " +
           "(:status IS NULL OR r.status = :status) " +
           "ORDER BY CASE r.severityLevel " +
           "  WHEN 'CRITICAL' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'MEDIUM' THEN 3 ELSE 4 END, " +
           "r.reportedAt DESC")
    List<EmergencyReport> findByFilters(@Param("type") String type,
                                        @Param("severity") String severity,
                                        @Param("status") String status);
}
