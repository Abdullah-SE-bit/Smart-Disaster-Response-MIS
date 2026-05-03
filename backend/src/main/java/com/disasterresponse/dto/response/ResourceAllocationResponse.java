package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceAllocationResponse {
    private Long allocationId;
    private Long approvalId;
    private Long resourceId;
    private String resourceType;
    private int quantityRequested;
    private String status;
    private Long warehouseId;
    private String warehouseName;
    private int currentQuantity;
    private int thresholdLevel;
    private Long reportId;
    private String reportLocation;
    private String reportStatus;
    private Long requestedBy;
    private String requesterName;
    private Long approvedBy;
    private String approverName;
    private String approvalStatus;
    private String approvalRemarks;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
}
