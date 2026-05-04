package com.disasterresponse.repository;

import com.disasterresponse.model.ApprovalRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** UC-22 to UC-24 */
@Repository
public interface ApprovalRepository extends JpaRepository<ApprovalRequest, Long> {
    List<ApprovalRequest> findByStatus(String status);
    List<ApprovalRequest> findByRequestedBy(Long userId);
    List<ApprovalRequest> findByRequestTypeAndStatus(String requestType, String status);
    List<ApprovalRequest> findByRequestTypeAndStatusOrderByRequestedAtDesc(String requestType, String status);
    List<ApprovalRequest> findByStatusOrderByRequestedAtDesc(String status);
    Optional<ApprovalRequest> findByRequestTypeAndReferenceId(String requestType, Long referenceId);
    List<ApprovalRequest> findByRequestTypeAndReferenceIdIn(String requestType, Collection<Long> referenceIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ApprovalRequest r WHERE r.requestId = :id")
    Optional<ApprovalRequest> findByIdForUpdate(@Param("id") Long requestId);

    /**
     * UC-24: Filtered approval history — all filters are optional (nullable = no filter).
     * Replaces the previous findAll() + in-memory filter pattern.
     */
    @Query("SELECT a FROM ApprovalRequest a WHERE " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:requestType IS NULL OR a.requestType = :requestType) AND " +
           "(:from IS NULL OR a.requestedAt >= :from) AND " +
           "(:to IS NULL OR a.requestedAt <= :to) " +
           "ORDER BY a.requestedAt DESC")
    List<ApprovalRequest> findByFilters(
            @Param("status")      String status,
            @Param("requestType") String requestType,
            @Param("from")        LocalDateTime from,
            @Param("to")          LocalDateTime to);
}
