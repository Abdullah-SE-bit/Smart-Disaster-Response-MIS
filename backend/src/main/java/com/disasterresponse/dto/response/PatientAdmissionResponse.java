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
public class PatientAdmissionResponse {
    private Long admissionId;
    private Long hospitalId;
    private String hospitalName;
    private Long reportId;
    private String reportLocation;
    private boolean critical;
    private String status;
    private LocalDateTime admittedAt;
    private LocalDateTime dischargedAt;
}
