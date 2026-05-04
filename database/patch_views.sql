USE [DRDB];
GO

-- =====================================================
-- Patch: Create/Replace missing views
-- =====================================================

CREATE OR ALTER VIEW dbo.vw_ActiveEmergencies
AS
SELECT
    report_id,
    location,
    disaster_type,
    severity_level,
    description,
    reported_at,
    status,
    reported_by
FROM dbo.EmergencyReports
WHERE status IN ('PENDING', 'ACTIVE');
GO

CREATE OR ALTER VIEW dbo.vw_LowStockResources
AS
SELECT
    r.resource_id,
    r.resource_type,
    r.quantity,
    r.threshold_level,
    r.warehouse_id
FROM dbo.Resources AS r
WHERE r.quantity <= r.threshold_level;
GO

CREATE OR ALTER VIEW dbo.vw_FinanceSummary
AS
SELECT
    t.transaction_type,
    t.report_id,
    CAST(t.transaction_date AS DATE) AS transaction_day,
    SUM(t.amount)          AS total_amount,
    COUNT_BIG(*)           AS transaction_count
FROM dbo.Transactions AS t
WHERE t.is_approved = 1
  AND (
      t.transaction_type <> 'PROCUREMENT'
      OR t.description LIKE '%| COST: PKR %'
  )
GROUP BY
    t.transaction_type,
    t.report_id,
    CAST(t.transaction_date AS DATE);
GO
