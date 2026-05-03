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

-- Resource management smoke checks
SELECT
    resource_id,
    resource_type,
    quantity,
    threshold_level,
    warehouse_id
FROM dbo.vw_LowStockResources
ORDER BY warehouse_id, resource_type;
GO

SELECT TOP (20)
    allocation_id,
    resource_id,
    report_id,
    quantity_dispatched,
    status,
    requested_by,
    approved_by,
    requested_at
FROM dbo.ResourceAllocations
ORDER BY requested_at DESC, allocation_id DESC;
GO

SELECT TOP (20)
    request_id,
    request_type,
    reference_id,
    status,
    requested_by,
    reviewed_by,
    requested_at,
    reviewed_at
FROM dbo.ApprovalRequests
WHERE request_type = 'RESOURCE_DISPATCH'
ORDER BY requested_at DESC, request_id DESC;
GO
