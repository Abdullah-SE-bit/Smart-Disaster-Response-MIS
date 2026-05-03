package com.disasterresponse.repository;

import com.disasterresponse.model.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** UC-10 to UC-14 - uses idx_resource_type */
@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByWarehouseId(Long warehouseId);
    List<Resource> findByResourceType(String resourceType);
    List<Resource> findByWarehouseIdAndResourceType(Long warehouseId, String resourceType);

    @Query(value = "SELECT resource_id, resource_type, quantity, threshold_level, warehouse_id FROM dbo.vw_LowStockResources",
           nativeQuery = true)
    List<Resource> findLowStockResources();

    @Modifying
    @Transactional
    @Query("UPDATE Resource r SET r.quantity = r.quantity + :qty WHERE r.resourceId = :id")
    int incrementQuantity(@Param("id") Long resourceId, @Param("qty") int quantity);
}
