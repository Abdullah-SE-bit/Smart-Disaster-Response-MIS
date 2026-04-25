package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** UC-04: Submit a new emergency report */
@Data
public class CreateReportRequest {
    @NotBlank private String location;
    @NotBlank private String disasterType;  // FLOOD|EARTHQUAKE|FIRE|OTHER
    @NotBlank private String severityLevel; // LOW|MEDIUM|HIGH|CRITICAL
    private String description;
}
