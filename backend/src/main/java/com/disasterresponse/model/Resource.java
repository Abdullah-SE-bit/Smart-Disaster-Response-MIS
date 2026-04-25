package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Inventory item stored in a warehouse — UC-10 to UC-14.
 * DB trigger fires on ResourceAllocation dispatch to deduct quantity.
 * Low-stock alert fires when quantity ≤ threshold_level.
 */
@Entity
@Table(name = "Resources")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "resource_id")
    private Long resourceId;

    @Column(name = "resource_type", nullable = false, length = 100)
    private String resourceType; // FOOD | WATER | MEDICINE | SHELTER

    @Column(nullable = false)
    private int quantity;

    @Column(name = "threshold_level")
    private int thresholdLevel; // triggers low-stock alert if quantity ≤ this

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId; // FK → Warehouses
}
