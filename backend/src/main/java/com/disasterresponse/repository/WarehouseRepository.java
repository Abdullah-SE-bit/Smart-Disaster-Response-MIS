package com.disasterresponse.repository;

import com.disasterresponse.model.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** UC-10, UC-11 */
@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {
}
