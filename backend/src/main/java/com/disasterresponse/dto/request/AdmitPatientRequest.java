package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** UC-16: Admit a patient to a hospital */
@Data
public class AdmitPatientRequest {
    @NotNull private Long hospitalId;
    @NotNull private Long reportId;
    private boolean isCritical;
}
