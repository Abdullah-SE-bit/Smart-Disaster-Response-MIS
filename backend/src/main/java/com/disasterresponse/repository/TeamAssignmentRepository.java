package com.disasterresponse.repository;

import com.disasterresponse.model.TeamAssignment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** UC-08, UC-09 */
@Repository
public interface TeamAssignmentRepository extends JpaRepository<TeamAssignment, Long> {
    List<TeamAssignment> findByTeamId(Long teamId);
    List<TeamAssignment> findByReportId(Long reportId);
    Optional<TeamAssignment> findByTeamIdAndStatus(Long teamId, String status);
    Optional<TeamAssignment> findFirstByTeamIdAndStatusIsNullOrderByAssignedAtDesc(Long teamId);
    Optional<TeamAssignment> findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(Long teamId, Collection<String> statuses);
    List<TeamAssignment> findByStatusIn(Collection<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT assignment FROM TeamAssignment assignment WHERE assignment.assignmentId = :id")
    Optional<TeamAssignment> findByIdForUpdate(@Param("id") Long assignmentId);
}
