package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Physical warehouse that stores disaster relief resources — UC-10 to UC-14.
 */
@Entity
@Table(name = "Warehouses")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 255)
    private String location;
}
