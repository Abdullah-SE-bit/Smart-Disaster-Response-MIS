package com.disasterresponse.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

/** UC-28 */
@Data
public class AuditLogResponse {
    private Long logId;
    private Long userId;
    private String username;
    private String action;
    private String tableAffected;
    private Long recordId;
    private LocalDateTime timestamp;
}
