package com.disasterresponse.repository;

import com.disasterresponse.model.ResourceAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** UC-11 to UC-13 */
@Repository
public interface ResourceAllocationRepository extends JpaRepository<ResourceAllocation, Long> {
    List<ResourceAllocation> findByReportId(Long reportId);
    List<ResourceAllocation> findByStatus(String status);
    List<ResourceAllocation> findByResourceIdAndStatus(Long resourceId, String status);
}
