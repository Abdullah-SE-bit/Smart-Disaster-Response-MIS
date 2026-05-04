-- =============================================================================
-- Populate.sql  –  Meaningful test data for DRDB
-- Users table and any FK columns referencing Users are intentionally omitted
-- (set to NULL where nullable; ApprovalRequests skipped as requested_by is NOT NULL)
-- Run against an existing DRDB database after drdb-schema.sql has been applied.
-- =============================================================================

USE [DRDB];
GO

-- -----------------------------------------------------------------------------
-- 1. WAREHOUSES
-- -----------------------------------------------------------------------------
INSERT INTO dbo.Warehouses (name, location) VALUES
    ('Central Relief Warehouse',      'Islamabad, Federal Capital'),
    ('Northern Supply Depot',         'Peshawar, Khyber Pakhtunkhwa'),
    ('Southern Distribution Hub',     'Karachi, Sindh'),
    ('Eastern Relief Center',         'Lahore, Punjab'),
    ('Western Aid Facility',          'Quetta, Balochistan');
GO

-- -----------------------------------------------------------------------------
-- 2. HOSPITALS
-- -----------------------------------------------------------------------------
INSERT INTO dbo.Hospitals (name, location, total_beds, available_beds) VALUES
    ('PIMS Hospital',           'Islamabad, Federal Capital',      500,  120),
    ('Lady Reading Hospital',   'Peshawar, Khyber Pakhtunkhwa',   800,  200),
    ('Civil Hospital Karachi',  'Karachi, Sindh',                 1200,  150),
    ('Services Hospital',       'Lahore, Punjab',                  700,  300),
    ('Bolan Medical Complex',   'Quetta, Balochistan',             400,   80);
GO

-- -----------------------------------------------------------------------------
-- 3. EMERGENCY REPORTS
--    reported_by left NULL (Users table excluded)
-- -----------------------------------------------------------------------------
INSERT INTO dbo.EmergencyReports (location, disaster_type, severity_level, description, reported_at, status, reported_by) VALUES
    -- ACTIVE incidents
    ('Nowshera, Khyber Pakhtunkhwa',   'FLOOD',      'CRITICAL', 'Severe flooding across Nowshera district. Multiple villages submerged; evacuation in progress.',                      '2025-07-15 06:30:00', 'ACTIVE',   NULL),
    ('Muzaffarabad, Azad Kashmir',     'EARTHQUAKE', 'HIGH',     '6.2 magnitude earthquake causing structural damage and casualties across the region.',                               '2025-07-18 14:45:00', 'ACTIVE',   NULL),
    ('SITE Industrial Area, Karachi',  'FIRE',       'MEDIUM',   'Large industrial fire at a chemical storage facility; three adjacent buildings at risk.',                             '2025-07-20 09:15:00', 'ACTIVE',   NULL),
    -- PENDING incidents
    ('Dera Ghazi Khan, Punjab',        'FLOOD',      'MEDIUM',   'Rising river levels threatening low-lying areas. Residents advised to evacuate.',                                   '2025-07-21 07:00:00', 'PENDING',  NULL),
    ('Gilgit-Baltistan Highway',       'OTHER',      'HIGH',     'Major landslide blocking the Karakoram Highway. Several vehicles reported trapped.',                                 '2025-07-21 11:30:00', 'PENDING',  NULL),
    -- RESOLVED incidents
    ('Sukkur, Sindh',                  'FLOOD',      'HIGH',     'Floodwater receded after emergency pumping operations. Displaced families returning home.',                          '2025-06-10 08:00:00', 'RESOLVED', NULL),
    ('Zhob, Balochistan',              'EARTHQUAKE', 'CRITICAL', '7.0 magnitude earthquake destroyed over 400 homes. Search-and-rescue operations concluded.',                         '2025-05-02 03:20:00', 'RESOLVED', NULL),
    ('Anarkali Bazaar, Lahore',        'FIRE',       'LOW',      'Electrical fire in a commercial market; contained within two hours with no casualties.',                             '2025-06-28 16:50:00', 'RESOLVED', NULL);
GO

-- -----------------------------------------------------------------------------
-- 4. RESCUE TEAMS
--    All inserted as AVAILABLE; TeamAssignments (section 7) will trigger
--    trg_UpdateTeamStatus, which automatically updates status.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.RescueTeams (team_name, team_type, current_location, status) VALUES
    ('Alpha Medical Response',  'MEDICAL', 'Nowshera, KPK',          'AVAILABLE'),
    ('Bravo Fire & Rescue',     'FIRE',    'Karachi, Sindh',          'AVAILABLE'),
    ('Charlie Search & Rescue', 'RESCUE',  'Muzaffarabad, AJK',       'AVAILABLE'),
    ('Delta Field Medics',      'MEDICAL', 'Islamabad, Federal',      'AVAILABLE'),
    ('Echo Disaster Response',  'RESCUE',  'Lahore, Punjab',          'AVAILABLE'),
    ('Foxtrot Fire Brigade',    'FIRE',    'Quetta, Balochistan',     'AVAILABLE');
GO

-- -----------------------------------------------------------------------------
-- 5. RESOURCES
--    warehouse_id values correspond to the IDENTITY sequence from section 1:
--      1 = Central (Islamabad), 2 = Northern (Peshawar), 3 = Southern (Karachi),
--      4 = Eastern (Lahore),    5 = Western (Quetta)
--    Some quantities are deliberately below threshold to exercise vw_LowStockResources.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.Resources (resource_type, quantity, threshold_level, warehouse_id) VALUES
    -- Warehouse 1 – Central (Islamabad)
    ('FOOD',     5000, 500,  1),
    ('WATER',    3000, 300,  1),
    ('MEDICINE', 1500, 200,  1),

    -- Warehouse 2 – Northern (Peshawar)
    ('FOOD',     2000, 400,  2),
    ('WATER',    1500, 200,  2),
    ('SHELTER',   300,  50,  2),

    -- Warehouse 3 – Southern (Karachi)
    ('FOOD',     8000, 1000, 3),
    ('MEDICINE', 2500,  300, 3),
    ('WATER',    5000,  500, 3),

    -- Warehouse 4 – Eastern (Lahore)
    ('FOOD',     3000,  500, 4),
    ('SHELTER',   500,  100, 4),
    ('MEDICINE', 1000,  150, 4),

    -- Warehouse 5 – Western (Quetta)  ← intentionally low-stock on FOOD & SHELTER
    ('FOOD',      180,  200, 5),   -- below threshold → appears in vw_LowStockResources
    ('WATER',     800,  100, 5),
    ('SHELTER',    45,   50, 5);   -- below threshold → appears in vw_LowStockResources
GO

-- -----------------------------------------------------------------------------
-- 6. RESOURCE ALLOCATIONS
--    resource_id and report_id reference IDENTITY values from sections 5 & 3.
--    requested_by / approved_by left NULL (Users excluded).
--    NOTE: The dispatch trigger fires only on UPDATE; plain INSERTs are safe here.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.ResourceAllocations (resource_id, report_id, quantity_dispatched, quantity_consumed, status, requested_by, approved_by, requested_at) VALUES
    -- Report 1 (Nowshera Flood) – approved and dispatched
    (1,  1, 500,  400, 'DISPATCHED', NULL, NULL, '2025-07-15 09:00:00'),  -- FOOD   from warehouse 1
    (2,  1, 300,  200, 'DISPATCHED', NULL, NULL, '2025-07-15 09:05:00'),  -- WATER  from warehouse 1
    (3,  1, 200,  150, 'APPROVED',   NULL, NULL, '2025-07-15 09:10:00'),  -- MEDICINE from warehouse 1

    -- Report 2 (Azad Kashmir EQ) – pending and approved
    (4,  2, 300,    0, 'APPROVED',   NULL, NULL, '2025-07-18 16:00:00'),  -- FOOD   from warehouse 2
    (8,  2, 150,    0, 'PENDING',    NULL, NULL, '2025-07-18 16:05:00'),  -- MEDICINE from warehouse 3

    -- Report 3 (Karachi Fire) – pending
    (9,  3, 100,    0, 'PENDING',    NULL, NULL, '2025-07-20 10:00:00'),  -- WATER  from warehouse 3

    -- Report 4 (DG Khan Flood) – pending approval
    (10, 4, 200,    0, 'PENDING',    NULL, NULL, '2025-07-21 08:00:00'),  -- FOOD   from warehouse 4

    -- Report 6 (Sukkur Flood – RESOLVED) – fully dispatched and consumed
    (7,  6, 800,  800, 'DISPATCHED', NULL, NULL, '2025-06-10 10:00:00'),  -- FOOD   from warehouse 3
    (5,  6, 400,  400, 'DISPATCHED', NULL, NULL, '2025-06-10 10:05:00');  -- WATER  from warehouse 2
GO

-- -----------------------------------------------------------------------------
-- 7. TEAM ASSIGNMENTS
--    trg_UpdateTeamStatus fires on INSERT and will sync RescueTeams.status.
--    Completed assignments include completed_at; active ones leave it NULL.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.TeamAssignments (team_id, report_id, assigned_at, completed_at, status) VALUES
    -- Active assignments (ASSIGNED / BUSY)
    (1, 1, '2025-07-15 07:00:00', NULL,                   'ASSIGNED'),  -- Alpha Medical → Nowshera Flood
    (3, 2, '2025-07-18 16:30:00', NULL,                   'ASSIGNED'),  -- Charlie SAR   → AJK Earthquake
    (2, 3, '2025-07-20 09:30:00', NULL,                   'BUSY'),      -- Bravo Fire    → Karachi Fire

    -- Completed assignments (resolved incidents)
    (4, 6, '2025-06-10 09:00:00', '2025-06-18 17:00:00', 'COMPLETED'), -- Delta Medical  → Sukkur Flood
    (5, 7, '2025-05-02 06:00:00', '2025-05-12 20:00:00', 'COMPLETED'), -- Echo SAR       → Balochistan EQ
    (6, 8, '2025-06-28 17:00:00', '2025-06-28 22:00:00', 'COMPLETED'); -- Foxtrot Fire   → Lahore Fire
GO
-- After the above INSERTs:
--   Teams 1, 3  → status = ASSIGNED
--   Team  2     → status = BUSY
--   Teams 4,5,6 → trigger sets COMPLETED, then trg_ResetTeamOnComplete resets to AVAILABLE

-- -----------------------------------------------------------------------------
-- 8. PATIENT ADMISSIONS
--    hospital_id and report_id reference IDENTITY values from sections 2 & 3.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.PatientAdmissions (hospital_id, report_id, admitted_at, discharged_at, is_critical, status) VALUES
    -- Nowshera Flood (report 1) → Lady Reading Hospital (nearest major facility)
    (2, 1, '2025-07-15 10:00:00', NULL,                   1, 'ADMITTED'),
    (2, 1, '2025-07-15 11:30:00', NULL,                   1, 'ADMITTED'),
    (2, 1, '2025-07-16 08:00:00', NULL,                   0, 'ADMITTED'),

    -- AJK Earthquake (report 2) → PIMS Hospital
    (1, 2, '2025-07-18 18:00:00', NULL,                   1, 'ADMITTED'),
    (1, 2, '2025-07-19 07:00:00', NULL,                   0, 'ADMITTED'),

    -- Karachi Fire (report 3) → Civil Hospital Karachi
    (3, 3, '2025-07-20 10:00:00', NULL,                   0, 'ADMITTED'),

    -- Sukkur Flood (report 6, RESOLVED) → Services Hospital – all discharged
    (4, 6, '2025-06-10 12:00:00', '2025-06-20 10:00:00', 1, 'DISCHARGED'),
    (4, 6, '2025-06-11 09:00:00', '2025-06-22 14:00:00', 0, 'DISCHARGED'),

    -- Balochistan EQ (report 7, RESOLVED) → Bolan Medical Complex – all discharged
    (5, 7, '2025-05-02 08:00:00', '2025-05-15 09:00:00', 1, 'DISCHARGED'),
    (5, 7, '2025-05-02 09:30:00', '2025-05-18 11:00:00', 1, 'DISCHARGED');
GO

-- -----------------------------------------------------------------------------
-- 9. TRANSACTIONS
--    recorded_by left NULL (Users excluded).
--    trg_AuditFinancialTransaction fires on INSERT and will auto-create AuditLog
--    entries for each row (action = 'TRANSACTION_RECORDED').
--    PROCUREMENT descriptions include '| COST: PKR <amount>' so they appear
--    in vw_FinanceSummary when approved.
-- -----------------------------------------------------------------------------
INSERT INTO dbo.Transactions (transaction_type, amount, report_id, description, recorded_by, transaction_date, is_approved) VALUES
    -- Donations (approved)
    ('DONATION',     500000.00, 1,    'Corporate donation from PakRelief Foundation for Nowshera flood relief.',                          NULL, '2025-07-15 12:00:00', 1),
    ('DONATION',     250000.00, 2,    'Government grant for AJK earthquake emergency response.',                                          NULL, '2025-07-19 09:00:00', 1),
    ('DONATION',      75000.00, NULL, 'Anonymous donor contribution to general disaster relief fund.',                                    NULL, '2025-07-20 14:00:00', 0),

    -- Expenses (approved and pending)
    ('EXPENSE',      120000.00, 1,    'Transport and logistics cost for deploying Alpha Medical team to Nowshera.',                        NULL, '2025-07-15 08:00:00', 1),
    ('EXPENSE',       45000.00, 3,    'Equipment rental for fire suppression operations in Karachi industrial area.',                      NULL, '2025-07-20 10:30:00', 0),
    ('EXPENSE',       80000.00, 6,    'Relief camp setup and maintenance costs during Sukkur flood operation.',                           NULL, '2025-06-11 10:00:00', 1),

    -- Procurements (description must contain '| COST: PKR ' for vw_FinanceSummary)
    ('PROCUREMENT',  320000.00, 1,    'Emergency food ration procurement – 500 units | COST: PKR 320000',                                 NULL, '2025-07-15 10:00:00', 1),
    ('PROCUREMENT',  180000.00, 2,    'Medical supplies procurement – antibiotics and wound dressings | COST: PKR 180000',                NULL, '2025-07-18 17:00:00', 1),
    ('PROCUREMENT',   95000.00, 4,    'Water purification tablets and portable filters for DG Khan deployment | COST: PKR 95000',         NULL, '2025-07-21 09:00:00', 0);
GO

-- -----------------------------------------------------------------------------
-- 10. AUDIT LOG  –  a few seed entries beyond what the triggers auto-create
--     user_id is nullable so NULL is used throughout (Users excluded).
-- -----------------------------------------------------------------------------
INSERT INTO dbo.AuditLog (user_id, action, table_affected, record_id, timestamp) VALUES
    (NULL, 'WAREHOUSE_REGISTERED',  'Warehouses',       1, '2025-01-10 08:00:00'),
    (NULL, 'HOSPITAL_REGISTERED',   'Hospitals',        1, '2025-01-10 08:05:00'),
    (NULL, 'TEAM_DEPLOYED',         'RescueTeams',      1, '2025-07-15 07:00:00'),
    (NULL, 'TEAM_DEPLOYED',         'RescueTeams',      3, '2025-07-18 16:30:00'),
    (NULL, 'LOW_STOCK_ALERT',       'Resources',       13, '2025-07-21 06:00:00'),  -- Quetta FOOD below threshold
    (NULL, 'LOW_STOCK_ALERT',       'Resources',       15, '2025-07-21 06:01:00');  -- Quetta SHELTER below threshold
GO

-- =============================================================================
-- Quick verification queries
-- =============================================================================

-- Active emergencies (should show reports 1-3 + 4-5 pending)
-- SELECT * FROM dbo.vw_ActiveEmergencies ORDER BY severity_level, reported_at;

-- Low-stock resources (should show warehouse 5 FOOD and SHELTER)
-- SELECT * FROM dbo.vw_LowStockResources;

-- Finance summary (approved transactions with correct PROCUREMENT format)
-- SELECT * FROM dbo.vw_FinanceSummary ORDER BY transaction_day DESC;
