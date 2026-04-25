package com.disasterresponse.dto.response;

import lombok.Data;

/** UC-10 — includes low-stock flag */
@Data
public class ResourceInventoryResponse {
    private Long resourceId;
    private String resourceType;
    private int quantity;
    private int thresholdLevel;
    private boolean isLowStock; // quantity <= thresholdLevel
    private String warehouseName;
    private Long warehouseId;
}
