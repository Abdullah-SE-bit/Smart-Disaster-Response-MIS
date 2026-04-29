package com.disasterresponse.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Repairs auth-related data written to legacy snake_case tables before the
 * physical naming strategy was aligned with the SQL Server schema.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyAuthDataMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        migrateAuditLog();
        migrateTokenBlacklist();
    }

    private void migrateAuditLog() {
        if (!tableExists("AuditLog") || !tableExists("audit_log")) {
            return;
        }

        int migratedRows = jdbcTemplate.update("""
                INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
                SELECT legacy.user_id,
                       legacy.action,
                       legacy.table_affected,
                       legacy.record_id,
                       legacy.timestamp
                FROM dbo.audit_log legacy
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM dbo.AuditLog canonical
                    WHERE ((canonical.user_id = legacy.user_id)
                           OR (canonical.user_id IS NULL AND legacy.user_id IS NULL))
                      AND canonical.action = legacy.action
                      AND ((canonical.table_affected = legacy.table_affected)
                           OR (canonical.table_affected IS NULL AND legacy.table_affected IS NULL))
                      AND ((canonical.record_id = legacy.record_id)
                           OR (canonical.record_id IS NULL AND legacy.record_id IS NULL))
                      AND canonical.timestamp = legacy.timestamp
                )
                """);

        if (migratedRows > 0) {
            log.warn("Migrated {} auth audit records from dbo.audit_log into dbo.AuditLog.", migratedRows);
        }
    }

    private void migrateTokenBlacklist() {
        if (!tableExists("TokenBlacklist") || !tableExists("token_blacklist")) {
            return;
        }

        int migratedRows = jdbcTemplate.update("""
                INSERT INTO dbo.TokenBlacklist (token, blacklisted_at)
                SELECT legacy.token, legacy.blacklisted_at
                FROM dbo.token_blacklist legacy
                WHERE NOT EXISTS (
                    SELECT 1
                    FROM dbo.TokenBlacklist canonical
                    WHERE canonical.token = legacy.token
                )
                """);

        if (migratedRows > 0) {
            log.warn("Migrated {} blacklisted JWTs from dbo.token_blacklist into dbo.TokenBlacklist.", migratedRows);
        }
    }

    private boolean tableExists(String tableName) {
        Integer tableCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.TABLES
                WHERE TABLE_SCHEMA = 'dbo' AND TABLE_NAME = ?
                """, Integer.class, tableName);
        return tableCount != null && tableCount > 0;
    }
}
