package com.disasterresponse.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

/** UC-19: Record an expense */
@Data
public class ExpenseRequest {
    @NotBlank private String category;    // TRANSPORTATION|MEDICAL|FOOD|SHELTER
    @Positive private BigDecimal amount;
    @NotBlank private String vendor;
    @NotNull  private Long reportId;
    private String description;
}
