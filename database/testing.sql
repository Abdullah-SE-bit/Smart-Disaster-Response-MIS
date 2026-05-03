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

-- Rescue team and hospital coordination smoke checks
SELECT TOP (20)
    team_id,
    team_name,
    team_type,
    current_location,
    status,
    created_at
FROM dbo.RescueTeams
ORDER BY
    CASE status
        WHEN 'AVAILABLE' THEN 0
        WHEN 'ASSIGNED' THEN 1
        WHEN 'BUSY' THEN 2
        ELSE 3
    END,
    team_id;
GO

SELECT TOP (20)
    assignment_id,
    team_id,
    report_id,
    assigned_at,
    completed_at,
    status
FROM dbo.TeamAssignments
ORDER BY assigned_at DESC, assignment_id DESC;
GO

SELECT TOP (20)
    hospital_id,
    name,
    location,
    total_beds,
    available_beds
FROM dbo.Hospitals
ORDER BY available_beds DESC, hospital_id;
GO

SELECT TOP (20)
    admission_id,
    hospital_id,
    report_id,
    admitted_at,
    discharged_at,
    is_critical,
    status
FROM dbo.PatientAdmissions
ORDER BY admitted_at DESC, admission_id DESC;
GO

USE DRDB;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Warehouses WHERE name = 'Central Warehouse')
    INSERT INTO dbo.Warehouses (name, location) VALUES ('Central Warehouse', 'Islamabad');

IF NOT EXISTS (SELECT 1 FROM dbo.Warehouses WHERE name = 'North Warehouse')
    INSERT INTO dbo.Warehouses (name, location) VALUES ('North Warehouse', 'Rawalpindi');

DECLARE @CentralWarehouseId BIGINT = (SELECT warehouse_id FROM dbo.Warehouses WHERE name = 'Central Warehouse');
DECLARE @NorthWarehouseId   BIGINT = (SELECT warehouse_id FROM dbo.Warehouses WHERE name = 'North Warehouse');

IF NOT EXISTS (SELECT 1 FROM dbo.Resources WHERE warehouse_id = @CentralWarehouseId AND resource_type = 'MEDICINE')
    INSERT INTO dbo.Resources (resource_type, quantity, threshold_level, warehouse_id)
    VALUES ('MEDICINE', 20, 5, @CentralWarehouseId);

IF NOT EXISTS (SELECT 1 FROM dbo.Resources WHERE warehouse_id = @CentralWarehouseId AND resource_type = 'WATER')
    INSERT INTO dbo.Resources (resource_type, quantity, threshold_level, warehouse_id)
    VALUES ('WATER', 50, 10, @CentralWarehouseId);

IF NOT EXISTS (SELECT 1 FROM dbo.Resources WHERE warehouse_id = @NorthWarehouseId AND resource_type = 'FOOD')
    INSERT INTO dbo.Resources (resource_type, quantity, threshold_level, warehouse_id)
    VALUES ('FOOD', 30, 8, @NorthWarehouseId);

IF NOT EXISTS (SELECT 1 FROM dbo.Resources WHERE warehouse_id = @NorthWarehouseId AND resource_type = 'SHELTER')
    INSERT INTO dbo.Resources (resource_type, quantity, threshold_level, warehouse_id)
    VALUES ('SHELTER', 12, 4, @NorthWarehouseId);

IF NOT EXISTS (SELECT 1 FROM dbo.RescueTeams WHERE team_name = 'Alpha Medical')
    INSERT INTO dbo.RescueTeams (team_name, team_type, current_location, status)
    VALUES ('Alpha Medical', 'MEDICAL', 'Islamabad', 'AVAILABLE');

IF NOT EXISTS (SELECT 1 FROM dbo.RescueTeams WHERE team_name = 'Bravo Fire')
    INSERT INTO dbo.RescueTeams (team_name, team_type, current_location, status)
    VALUES ('Bravo Fire', 'FIRE', 'Rawalpindi', 'AVAILABLE');

IF NOT EXISTS (SELECT 1 FROM dbo.RescueTeams WHERE team_name = 'Charlie Rescue')
    INSERT INTO dbo.RescueTeams (team_name, team_type, current_location, status)
    VALUES ('Charlie Rescue', 'RESCUE', 'Murree', 'AVAILABLE');

IF NOT EXISTS (SELECT 1 FROM dbo.Hospitals WHERE name = 'City Hospital')
    INSERT INTO dbo.Hospitals (name, location, total_beds, available_beds)
    VALUES ('City Hospital', 'Islamabad', 20, 8);

IF NOT EXISTS (SELECT 1 FROM dbo.Hospitals WHERE name = 'North Medical Center')
    INSERT INTO dbo.Hospitals (name, location, total_beds, available_beds)
    VALUES ('North Medical Center', 'Rawalpindi', 15, 0);
GO
