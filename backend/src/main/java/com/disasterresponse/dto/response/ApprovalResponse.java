package com.disasterresponse.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ApprovalResponse {
    private Long requestId;
    private String requestType;
    private Long referenceId;
    private String status;
    private Long requestedBy;
    private String requesterName;
    private Long reviewedBy;
    private String reviewerName;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
    private String remarks;
    private String approverRole;
    private Long pendingAgeMinutes;
    private boolean escalated;

    private Long reportId;
    private String reportLocation;
    private String reportStatus;

    private Long resourceId;
    private String resourceType;
    private Integer quantityRequested;
    private Integer quantityConsumed;
    private Integer currentQuantity;
    private Integer thresholdLevel;
    private String warehouseName;

    private Long teamId;
    private String teamName;
    private String teamType;
    private String currentLocation;
    private String teamStatus;
    private String assignmentStatus;

    private String transactionType;
    private BigDecimal transactionAmount;
    private String transactionDescription;
}
