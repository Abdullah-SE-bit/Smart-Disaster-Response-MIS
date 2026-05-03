package com.disasterresponse.repository;

import com.disasterresponse.model.TeamAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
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
    Optional<TeamAssignment> findFirstByTeamIdAndStatusInOrderByAssignedAtDesc(Long teamId, Collection<String> statuses);
    List<TeamAssignment> findByStatusIn(Collection<String> statuses);
}
