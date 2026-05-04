package com.disasterresponse.service;

import com.disasterresponse.model.AuditLog;
import com.disasterresponse.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private static final DateTimeFormatter EXPORT_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final AuditLogRepository auditLogRepository;

    public void logAction(Long userId, String action, String tableAffected, Long recordId) {
        AuditLog log = AuditLog.builder()
                .userId(userId)
                .action(action)
                .tableAffected(tableAffected)
                .recordId(recordId)
                .build();
        auditLogRepository.save(log);
    }

    public Page<AuditLog> getAuditLogs(Long userId,
                                       String action,
                                       String tableAffected,
                                       LocalDateTime from,
                                       LocalDateTime to,
                                       Pageable pageable) {
        return auditLogRepository.findByFilters(
                userId,
                normalize(action),
                normalize(tableAffected),
                from,
                to,
                pageable
        );
    }

    public String exportAuditLogs(Long userId,
                                  String action,
                                  String tableAffected,
                                  LocalDateTime from,
                                  LocalDateTime to) {
        List<AuditLog> logs = auditLogRepository.findByFiltersForExport(
                userId,
                normalize(action),
                normalize(tableAffected),
                from,
                to
        );

        StringBuilder csv = new StringBuilder();
        csv.append("logId,userId,action,tableAffected,recordId,timestamp\n");
        logs.forEach(log -> csv.append(csvField(log.getLogId()))
                .append(',')
                .append(csvField(log.getUserId()))
                .append(',')
                .append(csvField(log.getAction()))
                .append(',')
                .append(csvField(log.getTableAffected()))
                .append(',')
                .append(csvField(log.getRecordId()))
                .append(',')
                .append(csvField(log.getTimestamp() == null ? null : EXPORT_FORMAT.format(log.getTimestamp())))
                .append('\n'));
        return csv.toString();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String csvField(Object value) {
        if (value == null) {
            return "";
        }

        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }
}
