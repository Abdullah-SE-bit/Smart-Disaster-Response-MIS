package com.disasterresponse.repository;

import com.disasterresponse.model.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** UC-10 to UC-14 — uses idx_resource_type */
@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByWarehouseId(Long warehouseId);
    List<Resource> findByResourceType(String resourceType);
    List<Resource> findByWarehouseIdAndResourceType(Long warehouseId, String resourceType);

    /** Returns all resources where quantity is at or below threshold — powers vw_LowStockResources logic */
    @Query("SELECT r FROM Resource r WHERE r.quantity <= r.thresholdLevel")
    List<Resource> findLowStockResources();

    @Modifying
    @Transactional
    @Query("UPDATE Resource r SET r.quantity = r.quantity + :qty WHERE r.resourceId = :id")
    int incrementQuantity(@Param("id") Long resourceId, @Param("qty") int quantity);
}
