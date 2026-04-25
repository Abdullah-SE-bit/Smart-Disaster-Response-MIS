package com.disasterresponse.controller;

import com.disasterresponse.model.AuditLog;
import com.disasterresponse.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * UC-28: GET /api/audit — Admin only, paginated audit trail
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            Pageable pageable) {
        LocalDateTime dateFrom = (from != null) ? from : LocalDateTime.now().minusMonths(1);
        LocalDateTime dateTo   = (to   != null) ? to   : LocalDateTime.now();
        return ResponseEntity.ok(auditService.getAuditLogs(userId, action, dateFrom, dateTo, pageable));
    }
}
