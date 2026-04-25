package com.disasterresponse.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

/** UC-11: Request resource allocation for a disaster incident */
@Data
public class ResourceAllocationRequest {
    @NotNull private Long resourceId;
    @NotNull private Long reportId;
    @Positive private int quantity;
}
