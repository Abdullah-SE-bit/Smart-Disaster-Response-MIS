package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** UC-23: Approve or reject a pending request */
@Data
public class ApprovalReviewRequest {
    @NotBlank private String decision; // APPROVED | REJECTED
    private String remarks; // Required if REJECTED
}
