IF DB_ID(N'DRDB') IS NULL
BEGIN
    CREATE DATABASE [DRDB];
END;
GO

USE [DRDB];
GO

IF OBJECT_ID(N'dbo.Users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Users (
        user_id BIGINT IDENTITY(1,1) NOT NULL,
        username VARCHAR(100) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        role VARCHAR(50) NOT NULL,
        full_name VARCHAR(150) NULL,
        email VARCHAR(150) NULL,
        is_active BIT NOT NULL CONSTRAINT DF_Users_IsActive DEFAULT (1),
        created_at DATETIME2 NOT NULL CONSTRAINT DF_Users_CreatedAt DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_Users PRIMARY KEY (user_id),
        CONSTRAINT UQ_Users_Username UNIQUE (username),
        CONSTRAINT CK_Users_Role CHECK (role IN ('ADMIN', 'OPERATOR', 'FIELD_OFFICER', 'WAREHOUSE_MANAGER', 'FINANCE_OFFICER'))
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'UX_Users_Email'
      AND object_id = OBJECT_ID(N'dbo.Users')
)
BEGIN
    CREATE UNIQUE INDEX UX_Users_Email
        ON dbo.Users(email)
        WHERE email IS NOT NULL;
END;
GO

IF OBJECT_ID(N'dbo.Warehouses', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Warehouses (
        warehouse_id BIGINT IDENTITY(1,1) NOT NULL,
        name VARCHAR(150) NOT NULL,
        location VARCHAR(255) NULL,
        CONSTRAINT PK_Warehouses PRIMARY KEY (warehouse_id)
    );
END;
GO

IF OBJECT_ID(N'dbo.Hospitals', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Hospitals (
        hospital_id BIGINT IDENTITY(1,1) NOT NULL,
        name VARCHAR(150) NOT NULL,
        location VARCHAR(255) NULL,
        total_beds INT NOT NULL,
        available_beds INT NOT NULL,
        CONSTRAINT PK_Hospitals PRIMARY KEY (hospital_id),
        CONSTRAINT CK_Hospitals_BedCounts CHECK (total_beds >= 0 AND available_beds >= 0 AND available_beds <= total_beds)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_Hospitals_Location'
      AND object_id = OBJECT_ID(N'dbo.Hospitals')
)
BEGIN
    CREATE INDEX IX_Hospitals_Location
        ON dbo.Hospitals(location);
END;
GO

IF OBJECT_ID(N'dbo.EmergencyReports', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.EmergencyReports (
        report_id BIGINT IDENTITY(1,1) NOT NULL,
        location VARCHAR(255) NOT NULL,
        disaster_type VARCHAR(100) NOT NULL,
        severity_level VARCHAR(50) NOT NULL,
        description VARCHAR(1000) NULL,
        reported_at DATETIME2 NOT NULL CONSTRAINT DF_EmergencyReports_ReportedAt DEFAULT (SYSDATETIME()),
        status VARCHAR(50) NOT NULL CONSTRAINT DF_EmergencyReports_Status DEFAULT ('PENDING'),
        reported_by BIGINT NULL,
        CONSTRAINT PK_EmergencyReports PRIMARY KEY (report_id),
        CONSTRAINT CK_EmergencyReports_DisasterType CHECK (disaster_type IN ('FLOOD', 'EARTHQUAKE', 'FIRE', 'OTHER')),
        CONSTRAINT CK_EmergencyReports_Severity CHECK (severity_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
        CONSTRAINT CK_EmergencyReports_Status CHECK (status IN ('PENDING', 'ACTIVE', 'RESOLVED')),
        CONSTRAINT FK_EmergencyReports_Users_ReportedBy FOREIGN KEY (reported_by) REFERENCES dbo.Users(user_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_EmergencyReports_Type_Severity_Status'
      AND object_id = OBJECT_ID(N'dbo.EmergencyReports')
)
BEGIN
    CREATE INDEX IX_EmergencyReports_Type_Severity_Status
        ON dbo.EmergencyReports(disaster_type, severity_level, status);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_EmergencyReports_Location'
      AND object_id = OBJECT_ID(N'dbo.EmergencyReports')
)
BEGIN
    CREATE INDEX IX_EmergencyReports_Location
        ON dbo.EmergencyReports(location);
END;
GO

IF OBJECT_ID(N'dbo.RescueTeams', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.RescueTeams (
        team_id BIGINT IDENTITY(1,1) NOT NULL,
        team_name VARCHAR(150) NULL,
        team_type VARCHAR(50) NULL,
        current_location VARCHAR(255) NULL,
        status VARCHAR(50) NOT NULL CONSTRAINT DF_RescueTeams_Status DEFAULT ('AVAILABLE'),
        created_at DATETIME2 NOT NULL CONSTRAINT DF_RescueTeams_CreatedAt DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_RescueTeams PRIMARY KEY (team_id),
        CONSTRAINT CK_RescueTeams_Type CHECK (team_type IS NULL OR team_type IN ('MEDICAL', 'FIRE', 'RESCUE')),
        CONSTRAINT CK_RescueTeams_Status CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'BUSY', 'COMPLETED'))
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_RescueTeams_Status_Type'
      AND object_id = OBJECT_ID(N'dbo.RescueTeams')
)
BEGIN
    CREATE INDEX IX_RescueTeams_Status_Type
        ON dbo.RescueTeams(status, team_type);
END;
GO

IF OBJECT_ID(N'dbo.Resources', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Resources (
        resource_id BIGINT IDENTITY(1,1) NOT NULL,
        resource_type VARCHAR(100) NOT NULL,
        quantity INT NOT NULL,
        threshold_level INT NOT NULL CONSTRAINT DF_Resources_ThresholdLevel DEFAULT (0),
        warehouse_id BIGINT NOT NULL,
        CONSTRAINT PK_Resources PRIMARY KEY (resource_id),
        CONSTRAINT CK_Resources_Type CHECK (resource_type IN ('FOOD', 'WATER', 'MEDICINE', 'SHELTER')),
        CONSTRAINT CK_Resources_Quantity CHECK (quantity >= 0),
        CONSTRAINT CK_Resources_Threshold CHECK (threshold_level >= 0),
        CONSTRAINT FK_Resources_Warehouses FOREIGN KEY (warehouse_id) REFERENCES dbo.Warehouses(warehouse_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_Resources_Warehouse_Type'
      AND object_id = OBJECT_ID(N'dbo.Resources')
)
BEGIN
    CREATE INDEX IX_Resources_Warehouse_Type
        ON dbo.Resources(warehouse_id, resource_type);
END;
GO

IF OBJECT_ID(N'dbo.ResourceAllocations', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ResourceAllocations (
        allocation_id BIGINT IDENTITY(1,1) NOT NULL,
        resource_id BIGINT NOT NULL,
        report_id BIGINT NOT NULL,
        quantity_dispatched INT NOT NULL CONSTRAINT DF_ResourceAllocations_QuantityDispatched DEFAULT (0),
        quantity_consumed INT NOT NULL CONSTRAINT DF_ResourceAllocations_QuantityConsumed DEFAULT (0),
        status VARCHAR(50) NOT NULL CONSTRAINT DF_ResourceAllocations_Status DEFAULT ('PENDING'),
        requested_by BIGINT NULL,
        approved_by BIGINT NULL,
        requested_at DATETIME2 NOT NULL CONSTRAINT DF_ResourceAllocations_RequestedAt DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_ResourceAllocations PRIMARY KEY (allocation_id),
        CONSTRAINT CK_ResourceAllocations_Status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DISPATCHED')),
        CONSTRAINT CK_ResourceAllocations_Dispatched CHECK (quantity_dispatched >= 0),
        CONSTRAINT CK_ResourceAllocations_Consumed CHECK (quantity_consumed >= 0),
        CONSTRAINT FK_ResourceAllocations_Resources FOREIGN KEY (resource_id) REFERENCES dbo.Resources(resource_id),
        CONSTRAINT FK_ResourceAllocations_EmergencyReports FOREIGN KEY (report_id) REFERENCES dbo.EmergencyReports(report_id),
        CONSTRAINT FK_ResourceAllocations_Users_RequestedBy FOREIGN KEY (requested_by) REFERENCES dbo.Users(user_id),
        CONSTRAINT FK_ResourceAllocations_Users_ApprovedBy FOREIGN KEY (approved_by) REFERENCES dbo.Users(user_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_ResourceAllocations_ReportId_Status'
      AND object_id = OBJECT_ID(N'dbo.ResourceAllocations')
)
BEGIN
    CREATE INDEX IX_ResourceAllocations_ReportId_Status
        ON dbo.ResourceAllocations(report_id, status);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_ResourceAllocations_ResourceId_Status'
      AND object_id = OBJECT_ID(N'dbo.ResourceAllocations')
)
BEGIN
    CREATE INDEX IX_ResourceAllocations_ResourceId_Status
        ON dbo.ResourceAllocations(resource_id, status);
END;
GO

IF OBJECT_ID(N'dbo.TeamAssignments', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TeamAssignments (
        assignment_id BIGINT IDENTITY(1,1) NOT NULL,
        team_id BIGINT NOT NULL,
        report_id BIGINT NOT NULL,
        assigned_at DATETIME2 NOT NULL CONSTRAINT DF_TeamAssignments_AssignedAt DEFAULT (SYSDATETIME()),
        completed_at DATETIME2 NULL,
        status VARCHAR(50) NULL,
        CONSTRAINT PK_TeamAssignments PRIMARY KEY (assignment_id),
        CONSTRAINT CK_TeamAssignments_Status CHECK (status IS NULL OR status IN ('ASSIGNED', 'BUSY', 'COMPLETED')),
        CONSTRAINT FK_TeamAssignments_RescueTeams FOREIGN KEY (team_id) REFERENCES dbo.RescueTeams(team_id),
        CONSTRAINT FK_TeamAssignments_EmergencyReports FOREIGN KEY (report_id) REFERENCES dbo.EmergencyReports(report_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_TeamAssignments_Team_Status'
      AND object_id = OBJECT_ID(N'dbo.TeamAssignments')
)
BEGIN
    CREATE INDEX IX_TeamAssignments_Team_Status
        ON dbo.TeamAssignments(team_id, status);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_TeamAssignments_ReportId'
      AND object_id = OBJECT_ID(N'dbo.TeamAssignments')
)
BEGIN
    CREATE INDEX IX_TeamAssignments_ReportId
        ON dbo.TeamAssignments(report_id);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_TeamAssignments_Status_AssignedAt'
      AND object_id = OBJECT_ID(N'dbo.TeamAssignments')
)
BEGIN
    CREATE INDEX IX_TeamAssignments_Status_AssignedAt
        ON dbo.TeamAssignments(status, assigned_at);
END;
GO

IF OBJECT_ID(N'dbo.PatientAdmissions', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PatientAdmissions (
        admission_id BIGINT IDENTITY(1,1) NOT NULL,
        hospital_id BIGINT NOT NULL,
        report_id BIGINT NOT NULL,
        admitted_at DATETIME2 NOT NULL CONSTRAINT DF_PatientAdmissions_AdmittedAt DEFAULT (SYSDATETIME()),
        discharged_at DATETIME2 NULL,
        is_critical BIT NOT NULL CONSTRAINT DF_PatientAdmissions_IsCritical DEFAULT (0),
        status VARCHAR(50) NOT NULL CONSTRAINT DF_PatientAdmissions_Status DEFAULT ('ADMITTED'),
        CONSTRAINT PK_PatientAdmissions PRIMARY KEY (admission_id),
        CONSTRAINT CK_PatientAdmissions_Status CHECK (status IN ('ADMITTED', 'DISCHARGED')),
        CONSTRAINT FK_PatientAdmissions_Hospitals FOREIGN KEY (hospital_id) REFERENCES dbo.Hospitals(hospital_id),
        CONSTRAINT FK_PatientAdmissions_EmergencyReports FOREIGN KEY (report_id) REFERENCES dbo.EmergencyReports(report_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_PatientAdmissions_Hospital_Status'
      AND object_id = OBJECT_ID(N'dbo.PatientAdmissions')
)
BEGIN
    CREATE INDEX IX_PatientAdmissions_Hospital_Status
        ON dbo.PatientAdmissions(hospital_id, status);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_PatientAdmissions_ReportId'
      AND object_id = OBJECT_ID(N'dbo.PatientAdmissions')
)
BEGIN
    CREATE INDEX IX_PatientAdmissions_ReportId
        ON dbo.PatientAdmissions(report_id);
END;
GO

IF OBJECT_ID(N'dbo.Transactions', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Transactions (
        transaction_id BIGINT IDENTITY(1,1) NOT NULL,
        transaction_type VARCHAR(50) NOT NULL,
        amount DECIMAL(18,2) NOT NULL,
        report_id BIGINT NULL,
        description VARCHAR(500) NULL,
        recorded_by BIGINT NULL,
        transaction_date DATETIME2 NOT NULL CONSTRAINT DF_Transactions_TransactionDate DEFAULT (SYSDATETIME()),
        is_approved BIT NOT NULL CONSTRAINT DF_Transactions_IsApproved DEFAULT (0),
        CONSTRAINT PK_Transactions PRIMARY KEY (transaction_id),
        CONSTRAINT CK_Transactions_Type CHECK (transaction_type IN ('DONATION', 'EXPENSE', 'PROCUREMENT')),
        CONSTRAINT CK_Transactions_Amount CHECK (amount >= 0),
        CONSTRAINT FK_Transactions_EmergencyReports FOREIGN KEY (report_id) REFERENCES dbo.EmergencyReports(report_id),
        CONSTRAINT FK_Transactions_Users_RecordedBy FOREIGN KEY (recorded_by) REFERENCES dbo.Users(user_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_Transactions_Date_Approved'
      AND object_id = OBJECT_ID(N'dbo.Transactions')
)
BEGIN
    CREATE INDEX IX_Transactions_Date_Approved
        ON dbo.Transactions(transaction_date, is_approved);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_Transactions_Type'
      AND object_id = OBJECT_ID(N'dbo.Transactions')
)
BEGIN
    CREATE INDEX IX_Transactions_Type
        ON dbo.Transactions(transaction_type);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_Transactions_ReportId'
      AND object_id = OBJECT_ID(N'dbo.Transactions')
)
BEGIN
    CREATE INDEX IX_Transactions_ReportId
        ON dbo.Transactions(report_id);
END;
GO

IF OBJECT_ID(N'dbo.ApprovalRequests', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ApprovalRequests (
        request_id BIGINT IDENTITY(1,1) NOT NULL,
        request_type VARCHAR(100) NOT NULL,
        reference_id BIGINT NULL,
        requested_by BIGINT NOT NULL,
        reviewed_by BIGINT NULL,
        status VARCHAR(50) NOT NULL CONSTRAINT DF_ApprovalRequests_Status DEFAULT ('PENDING'),
        requested_at DATETIME2 NOT NULL CONSTRAINT DF_ApprovalRequests_RequestedAt DEFAULT (SYSDATETIME()),
        reviewed_at DATETIME2 NULL,
        remarks VARCHAR(500) NULL,
        CONSTRAINT PK_ApprovalRequests PRIMARY KEY (request_id),
        CONSTRAINT CK_ApprovalRequests_Type CHECK (request_type IN ('RESOURCE_DISPATCH', 'TEAM_DEPLOYMENT', 'FINANCIAL')),
        CONSTRAINT CK_ApprovalRequests_Status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
        CONSTRAINT FK_ApprovalRequests_Users_RequestedBy FOREIGN KEY (requested_by) REFERENCES dbo.Users(user_id),
        CONSTRAINT FK_ApprovalRequests_Users_ReviewedBy FOREIGN KEY (reviewed_by) REFERENCES dbo.Users(user_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_ApprovalRequests_Status_RequestedAt'
      AND object_id = OBJECT_ID(N'dbo.ApprovalRequests')
)
BEGIN
    CREATE INDEX IX_ApprovalRequests_Status_RequestedAt
        ON dbo.ApprovalRequests(status, requested_at DESC);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_ApprovalRequests_RequestedBy'
      AND object_id = OBJECT_ID(N'dbo.ApprovalRequests')
)
BEGIN
    CREATE INDEX IX_ApprovalRequests_RequestedBy
        ON dbo.ApprovalRequests(requested_by);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_ApprovalRequests_RequestType_Status'
      AND object_id = OBJECT_ID(N'dbo.ApprovalRequests')
)
BEGIN
    CREATE INDEX IX_ApprovalRequests_RequestType_Status
        ON dbo.ApprovalRequests(request_type, status);
END;
GO

IF OBJECT_ID(N'dbo.AuditLog', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.AuditLog (
        log_id BIGINT IDENTITY(1,1) NOT NULL,
        user_id BIGINT NULL,
        action VARCHAR(255) NOT NULL,
        table_affected VARCHAR(100) NULL,
        record_id BIGINT NULL,
        timestamp DATETIME2 NOT NULL CONSTRAINT DF_AuditLog_Timestamp DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_AuditLog PRIMARY KEY (log_id),
        CONSTRAINT FK_AuditLog_Users FOREIGN KEY (user_id) REFERENCES dbo.Users(user_id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_AuditLog_Timestamp'
      AND object_id = OBJECT_ID(N'dbo.AuditLog')
)
BEGIN
    CREATE INDEX IX_AuditLog_Timestamp
        ON dbo.AuditLog(timestamp DESC);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_AuditLog_UserId_Timestamp'
      AND object_id = OBJECT_ID(N'dbo.AuditLog')
)
BEGIN
    CREATE INDEX IX_AuditLog_UserId_Timestamp
        ON dbo.AuditLog(user_id, timestamp DESC);
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = N'IX_AuditLog_Action_Timestamp'
      AND object_id = OBJECT_ID(N'dbo.AuditLog')
)
BEGIN
    CREATE INDEX IX_AuditLog_Action_Timestamp
        ON dbo.AuditLog(action, timestamp DESC);
END;
GO

IF OBJECT_ID(N'dbo.TokenBlacklist', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TokenBlacklist (
        token_id BIGINT IDENTITY(1,1) NOT NULL,
        token VARCHAR(512) NOT NULL,
        blacklisted_at DATETIME2 NOT NULL CONSTRAINT DF_TokenBlacklist_BlacklistedAt DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_TokenBlacklist PRIMARY KEY (token_id),
        CONSTRAINT UQ_TokenBlacklist_Token UNIQUE (token)
    );
END;
GO

IF OBJECT_ID(N'dbo.ResourceAllocations', N'U') IS NOT NULL
BEGIN
    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE name = N'CK_ResourceAllocations_Status'
          AND parent_object_id = OBJECT_ID(N'dbo.ResourceAllocations')
    )
    BEGIN
        ALTER TABLE dbo.ResourceAllocations
            DROP CONSTRAINT CK_ResourceAllocations_Status;
    END;

    ALTER TABLE dbo.ResourceAllocations WITH CHECK
        ADD CONSTRAINT CK_ResourceAllocations_Status
            CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DISPATCHED'));
END;
GO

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

CREATE OR ALTER TRIGGER dbo.trg_UpdateResourceAfterAllocation
ON dbo.ResourceAllocations
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF NOT UPDATE(status)
    BEGIN
        RETURN;
    END;

    DECLARE @DispatchChanges TABLE (
        resource_id BIGINT NOT NULL,
        quantity_dispatched INT NOT NULL,
        approved_by BIGINT NULL
    );

    INSERT INTO @DispatchChanges (resource_id, quantity_dispatched, approved_by)
    SELECT
        i.resource_id,
        i.quantity_dispatched,
        i.approved_by
    FROM inserted AS i
    INNER JOIN deleted AS d
        ON d.allocation_id = i.allocation_id
    WHERE i.status = 'DISPATCHED'
      AND ISNULL(d.status, '') <> 'DISPATCHED';

    IF NOT EXISTS (SELECT 1 FROM @DispatchChanges)
    BEGIN
        RETURN;
    END;

    IF EXISTS (
        SELECT 1
        FROM dbo.Resources AS r
        INNER JOIN (
            SELECT
                resource_id,
                SUM(quantity_dispatched) AS total_dispatched
            FROM @DispatchChanges
            GROUP BY resource_id
        ) AS dc
            ON dc.resource_id = r.resource_id
        WHERE r.quantity - dc.total_dispatched < 0
    )
    BEGIN
        THROW 50001, 'Dispatch would reduce resource quantity below zero.', 1;
    END;

    UPDATE r
    SET r.quantity = r.quantity - dc.total_dispatched
    FROM dbo.Resources AS r
    INNER JOIN (
        SELECT
            resource_id,
            SUM(quantity_dispatched) AS total_dispatched
        FROM @DispatchChanges
        GROUP BY resource_id
    ) AS dc
        ON dc.resource_id = r.resource_id;

    INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp)
    SELECT
        dc.approved_by,
        'LOW_STOCK_ALERT',
        'Resources',
        r.resource_id,
        SYSDATETIME()
    FROM (
        SELECT
            resource_id,
            MAX(approved_by) AS approved_by
        FROM @DispatchChanges
        GROUP BY resource_id
    ) AS dc
    INNER JOIN dbo.Resources AS r
        ON r.resource_id = dc.resource_id
    WHERE r.quantity <= r.threshold_level;
END;
GO

IF OBJECT_ID(N'dbo.PatientAdmissions', N'U') IS NOT NULL
BEGIN
    IF COL_LENGTH(N'dbo.PatientAdmissions', N'discharged_at') IS NULL
    BEGIN
        ALTER TABLE dbo.PatientAdmissions
            ADD discharged_at DATETIME2 NULL;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.trg_UpdateTeamStatus
ON dbo.TeamAssignments
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF NOT UPDATE(status)
    BEGIN
        RETURN;
    END;

    UPDATE rt
    SET rt.status = i.status
    FROM dbo.RescueTeams AS rt
    INNER JOIN inserted AS i
        ON i.team_id = rt.team_id
    WHERE i.status IN ('ASSIGNED', 'BUSY', 'COMPLETED');
END;
GO

CREATE OR ALTER TRIGGER dbo.trg_ResetTeamOnComplete
ON dbo.RescueTeams
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF NOT UPDATE(status)
    BEGIN
        RETURN;
    END;

    UPDATE rt
    SET rt.status = 'AVAILABLE'
    FROM dbo.RescueTeams AS rt
    INNER JOIN inserted AS i
        ON i.team_id = rt.team_id
    INNER JOIN deleted AS d
        ON d.team_id = i.team_id
    WHERE i.status = 'COMPLETED'
      AND ISNULL(d.status, '') <> 'COMPLETED';
END;
GO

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
    CAST(t.transaction_date AS DATE);
GO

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
END;
GO
