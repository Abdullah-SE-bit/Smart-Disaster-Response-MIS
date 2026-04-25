package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** UC-08: Assign a rescue team to an emergency report */
@Data
public class AssignTeamRequest {
    @NotNull private Long teamId;
    @NotNull private Long reportId;
}
