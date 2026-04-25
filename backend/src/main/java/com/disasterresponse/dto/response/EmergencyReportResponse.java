package com.disasterresponse.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

/** UC-04, UC-05, UC-06 */
@Data
public class EmergencyReportResponse {
    private Long reportId;
    private String location;
    private String disasterType;
    private String severityLevel;
    private String status;
    private LocalDateTime reportedAt;
    private String reportedByName;
    private String description;
}
