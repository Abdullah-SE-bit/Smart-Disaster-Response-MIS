package com.disasterresponse.repository;

import com.disasterresponse.model.RescueTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** UC-07, UC-08, UC-09 — uses idx_team_status_type */
@Repository
public interface TeamRepository extends JpaRepository<RescueTeam, Long> {
    List<RescueTeam> findByStatus(String status);
    List<RescueTeam> findByTeamTypeAndStatus(String teamType, String status);
    List<RescueTeam> findByTeamType(String teamType);
}
