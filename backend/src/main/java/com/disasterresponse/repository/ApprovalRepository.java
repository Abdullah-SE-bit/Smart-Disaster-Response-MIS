package com.disasterresponse.repository;

import com.disasterresponse.model.ApprovalRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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
}
