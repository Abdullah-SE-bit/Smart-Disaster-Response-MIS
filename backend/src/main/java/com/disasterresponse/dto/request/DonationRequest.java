package com.disasterresponse.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

/** UC-18: Record a donation */
@Data
public class DonationRequest {
    @NotBlank  private String donorName;
    @Positive  private BigDecimal amount;
    @NotNull   private Long reportId;   // linked disaster event
    private String description;
}
