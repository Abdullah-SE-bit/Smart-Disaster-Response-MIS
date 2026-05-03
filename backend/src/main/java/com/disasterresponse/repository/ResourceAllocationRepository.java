package com.disasterresponse.repository;

import com.disasterresponse.model.ResourceAllocation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** UC-11 to UC-13 */
@Repository
public interface ResourceAllocationRepository extends JpaRepository<ResourceAllocation, Long> {
    List<ResourceAllocation> findByReportId(Long reportId);
    List<ResourceAllocation> findByStatus(String status);
    List<ResourceAllocation> findByReportIdAndStatus(Long reportId, String status);
    List<ResourceAllocation> findByResourceIdAndStatus(Long resourceId, String status);
    List<ResourceAllocation> findByStatusInOrderByRequestedAtDesc(Collection<String> statuses);
    List<ResourceAllocation> findAllByOrderByRequestedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM ResourceAllocation a WHERE a.allocationId = :id")
    Optional<ResourceAllocation> findByIdForUpdate(@Param("id") Long allocationId);
}
