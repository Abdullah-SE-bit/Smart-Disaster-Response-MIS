package com.disasterresponse.repository;

import com.disasterresponse.model.ApprovalRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** UC-22 to UC-24 */
@Repository
public interface ApprovalRepository extends JpaRepository<ApprovalRequest, Long> {
    List<ApprovalRequest> findByStatus(String status);
    List<ApprovalRequest> findByRequestedBy(Long userId);
    List<ApprovalRequest> findByRequestTypeAndStatus(String requestType, String status);
    List<ApprovalRequest> findByStatusOrderByRequestedAtDesc(String status);
}
