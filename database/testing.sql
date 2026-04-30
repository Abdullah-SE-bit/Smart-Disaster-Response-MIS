USE [DRDB];
GO

-- Emergency reporting smoke checks
SELECT TOP (20)
    report_id,
    location,
    disaster_type,
    severity_level,
    status,
    reported_by,
    reported_at
FROM dbo.EmergencyReports
ORDER BY reported_at DESC, report_id DESC;
GO

SELECT TOP (20)
    log_id,
    user_id,
    action,
    table_affected,
    record_id,
    timestamp
FROM dbo.AuditLog
WHERE action IN ('SUBMIT_REPORT', 'UPDATE_STATUS')
ORDER BY timestamp DESC, log_id DESC;
GO