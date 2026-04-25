package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** UC-06, UC-09: Update status of a report or team */
@Data
public class UpdateStatusRequest {
    @NotBlank private String newStatus;
}
