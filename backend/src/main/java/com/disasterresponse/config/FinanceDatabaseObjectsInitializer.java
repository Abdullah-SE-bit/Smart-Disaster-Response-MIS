package com.disasterresponse.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures the Phase 5 finance view and trigger exist even when the local DRDB
 * instance was created before the latest schema script was applied.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FinanceDatabaseObjectsInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureFinanceSummaryView();
        ensureFinancialAuditTrigger();
        backfillRecordedTransactionAudit();
        backfillApprovedTransactionAudit();
    }

    private void ensureFinanceSummaryView() {
        jdbcTemplate.execute("""
                CREATE OR ALTER VIEW dbo.vw_FinanceSummary
                AS
                SELECT
                    t.transaction_type,
                    t.report_id,
                    CAST(t.transaction_date AS DATE) AS transaction_day,
                    SUM(t.amount) AS total_amount,
                    COUNT_BIG(*) AS transaction_count
                FROM dbo.Transactions AS t
                WHERE t.is_approved = 1
                  AND (
                      t.transaction_type <> 'PROCUREMENT'
                      OR t.description LIKE '%| COST: PKR %'
                  )
                GROUP BY
                    t.transaction_type,
                    t.report_id,
                    CAST(t.transaction_date AS DATE)
                """);
    }

    private void ensureFinancialAuditTrigger() {
        jdbcTemplate.execute("""
                CREATE OR ALTER TRIGGER dbo.trg_AuditFinancialTransaction
                ON dbo.Transactions
                AFTER INSERT, UPDATE
                AS
                BEGIN
                    SET NOCOUNT ON;

                    INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
                    SELECT
                        i.recorded_by,
                        'TRANSACTION_RECORDED',
                        'Transactions',
                        i.transaction_id,
                        SYSDATETIME()
                    FROM inserted AS i
                    LEFT JOIN deleted AS d
                      ON d.transaction_id = i.transaction_id
                    WHERE d.transaction_id IS NULL;

                    INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
                    SELECT
                        COALESCE(approval.reviewed_by, i.recorded_by),
                        'TRANSACTION_APPROVED',
                        'Transactions',
                        i.transaction_id,
                        SYSDATETIME()
                    FROM inserted AS i
                    INNER JOIN deleted AS d
                      ON d.transaction_id = i.transaction_id
                    OUTER APPLY (
                        SELECT TOP 1 r.reviewed_by
                        FROM dbo.ApprovalRequests AS r
                        WHERE r.request_type = 'FINANCIAL'
                          AND r.reference_id = i.transaction_id
                          AND r.status = 'APPROVED'
                        ORDER BY r.reviewed_at DESC, r.request_id DESC
                    ) AS approval
                    WHERE d.is_approved = 0
                      AND i.is_approved = 1;
                END
                """);
    }

    private void backfillRecordedTransactionAudit() {
        int insertedRows = jdbcTemplate.update("""
                INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
                SELECT
                    t.recorded_by,
                    'TRANSACTION_RECORDED',
                    'Transactions',
                    t.transaction_id,
                    t.transaction_date
                FROM dbo.Transactions AS t
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM dbo.AuditLog AS existing
                    WHERE existing.action = 'TRANSACTION_RECORDED'
                      AND existing.table_affected = 'Transactions'
                      AND existing.record_id = t.transaction_id
                )
                """);

        if (insertedRows > 0) {
            log.warn("Backfilled {} missing transaction-recorded audit entries.", insertedRows);
        }
    }

    private void backfillApprovedTransactionAudit() {
        int insertedRows = jdbcTemplate.update("""
                INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
                SELECT
                    COALESCE(approval.reviewed_by, t.recorded_by),
                    'TRANSACTION_APPROVED',
                    'Transactions',
                    t.transaction_id,
                    COALESCE(approval.reviewed_at, t.transaction_date)
                FROM dbo.Transactions AS t
                OUTER APPLY (
                    SELECT TOP 1 r.reviewed_by, r.reviewed_at
                    FROM dbo.ApprovalRequests AS r
                    WHERE r.request_type = 'FINANCIAL'
                      AND r.reference_id = t.transaction_id
                      AND r.status = 'APPROVED'
                    ORDER BY r.reviewed_at DESC, r.request_id DESC
                ) AS approval
                WHERE t.is_approved = 1
                  AND NOT EXISTS (
                      SELECT 1
                      FROM dbo.AuditLog AS existing
                      WHERE existing.action = 'TRANSACTION_APPROVED'
                        AND existing.table_affected = 'Transactions'
                        AND existing.record_id = t.transaction_id
                  )
                """);

        if (insertedRows > 0) {
            log.warn("Backfilled {} missing transaction-approved audit entries.", insertedRows);
        }
    }
}
