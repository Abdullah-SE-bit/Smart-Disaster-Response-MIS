package com.disasterresponse.repository;

import com.disasterresponse.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:tableAffected IS NULL OR a.tableAffected = :tableAffected) AND " +
           "a.timestamp BETWEEN :from AND :to " +
           "ORDER BY a.timestamp DESC")
    Page<AuditLog> findByFilters(@Param("userId") Long userId,
                                 @Param("action") String action,
                                 @Param("tableAffected") String tableAffected,
                                 @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to,
                                 Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:tableAffected IS NULL OR a.tableAffected = :tableAffected) AND " +
           "a.timestamp BETWEEN :from AND :to " +
           "ORDER BY a.timestamp DESC")
    List<AuditLog> findByFiltersForExport(@Param("userId") Long userId,
                                          @Param("action") String action,
                                          @Param("tableAffected") String tableAffected,
                                          @Param("from") LocalDateTime from,
                                          @Param("to") LocalDateTime to);
}
