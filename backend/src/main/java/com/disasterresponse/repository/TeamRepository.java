package com.disasterresponse.repository;

import com.disasterresponse.model.RescueTeam;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** UC-07, UC-08, UC-09 - uses idx_team_status_type */
@Repository
public interface TeamRepository extends JpaRepository<RescueTeam, Long> {
    List<RescueTeam> findByStatus(String status);
    List<RescueTeam> findByTeamTypeAndStatus(String teamType, String status);
    List<RescueTeam> findByTeamType(String teamType);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM RescueTeam t WHERE t.teamId = :id")
    Optional<RescueTeam> findByIdForUpdate(@Param("id") Long teamId);
}
