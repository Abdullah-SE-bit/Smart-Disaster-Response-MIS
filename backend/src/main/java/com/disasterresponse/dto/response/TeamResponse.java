package com.disasterresponse.dto.response;

import lombok.Data;

/** UC-07, UC-08, UC-09 */
@Data
public class TeamResponse {
    private Long teamId;
    private String teamName;
    private String teamType;
    private String currentLocation;
    private String status;
    private Long activeAssignmentId;
}
