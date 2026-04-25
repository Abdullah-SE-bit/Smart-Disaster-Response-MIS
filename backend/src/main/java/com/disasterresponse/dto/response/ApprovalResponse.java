package com.disasterresponse.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

/** UC-22, UC-23, UC-24 */
@Data
public class ApprovalResponse {
    private Long requestId;
    private String requestType;
    private Long referenceId;
    private String status;
    private String requesterName;
    private String reviewerName;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
    private String remarks;
}
