# Manual Workflow Testing Tutorial

This document explains how to manually test phases 1 to 4 of the project.

Covered scope:

1. Phase 1: Authentication, logout, RBAC, user management
2. Phase 2: Emergency reporting
3. Phase 3: Resource management
4. Phase 4: Rescue team and hospital coordination

SMTP is currently disabled. Ignore email delivery. Use known temporary passwords during user creation.

## 1. Prerequisites

Make sure these are ready:

- SQL Server is running
- Java 21 is installed
- Node.js and npm are installed

Run the schema first:

```sql
database/drdb-schema.sql
```

Create local database config from `db.properties.example`:

```properties
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=DRDB;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=YourPasswordHere
```

If backend port `8080` is busy, create `local.properties` and override `server.port`.

## 2. Start the Application

Backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Frontend:

```powershell
cd frontend
npm install
npm start
```

Default URLs:

- Frontend: `http://localhost:3000`
- Backend: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui/index.html`

## 3. Bootstrap Admin Login

On first startup, the backend creates an admin account if `Users` is empty.

Default admin credentials:

- Username: `admin`
- Password: `Admin@12345`

Login at `http://localhost:3000/login`.

## 4. Seed Operational Data

The UI does not create warehouses, resources, rescue teams, or hospitals. Seed them once in SQL Server.

Run this script in SSMS or your SQL console:

```sql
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
```

Expected result:

- At least 2 warehouses
- At least 4 resources
- At least 3 rescue teams
- At least 2 hospitals, one of them already full

## 5. Create Test Users

Login as admin and open `/admin`.

Create these users from the User Management form. Enter the temporary passwords manually so testing is predictable:

| Role | Username | Password |
|---|---|---|
| Operator | `operator1` | `Operator9!` |
| Warehouse Manager | `warehouse1` | `Warehouse9!` |
| Field Officer | `field1` | `Field999!` |
| Finance Officer | `finance1` | `Finance999!` |
| Throwaway user for deactivation test | `tempinactive` | `Tempuser9!` |

Expected result:

- User is created successfully
- The response message confirms account creation
- No email is required

## 6. Recommended Test Setup

Use separate browser profiles or incognito windows:

- Window A: admin
- Window B: operator
- Window C: warehouse manager
- Window D: field officer

This makes workflow handoff testing much easier.

## 7. Phase 1 Manual Tests

### 7.1 Login

1. Login as `operator1`.
2. Confirm you land on `/operator`.
3. Logout.
4. Login as `warehouse1`.
5. Confirm you land on `/warehouse`.
6. Logout.

Expected result:

- Successful login redirects to the dashboard for that role
- Logout returns to `/login`

### 7.2 Role-Based Access Control

Frontend check:

1. Login as `operator1`.
2. Manually browse to `http://localhost:3000/admin`.

Expected result:

- You should be redirected back to `/operator`

Backend check:

1. Login as `operator1`.
2. Copy the JWT from browser local storage or use Swagger after authorizing.
3. Call `GET /api/admin/users`.

Expected result:

- Backend returns `403 Access denied`

### 7.3 User Deactivation

1. Login as admin.
2. Deactivate `tempinactive`.
3. Try to login as `tempinactive`.

Expected result:

- Login should fail with an inactive/deactivated account message

## 8. Phase 2 Manual Tests

### 8.1 Submit Emergency Report

1. Login as `operator1`.
2. Open `/operator`.
3. In "Submit emergency report", create a report:
   - Location: `Sector G-10, Islamabad`
   - Disaster type: `FLOOD`
   - Severity: `HIGH`
   - Description: `Water entering homes`

Expected result:

- Success message with report ID
- Report appears in the incidents dashboard
- Initial status is `PENDING`

### 8.2 View and Filter Emergency Reports

1. Stay on the operator dashboard.
2. Filter by:
   - Disaster type: `FLOOD`
   - Severity: `HIGH`
3. Apply filters.

Expected result:

- The created report is visible
- Sorting shows higher severity first

### 8.3 Update Emergency Report Status

1. Open the report detail panel.
2. Change status from `PENDING` to `ACTIVE`.

Expected result:

- Status changes to `ACTIVE`
- The same report is now usable in phases 3 and 4

Do not resolve this report yet. Keep it `ACTIVE` for the next workflows.

## 9. Phase 3 Manual Tests

### 9.1 View Warehouse Inventory

1. Login as `warehouse1`.
2. Open `/warehouse`.
3. Review the inventory table.
4. Filter by warehouse and resource type.

Expected result:

- Inventory is visible
- Low-stock items are highlighted

### 9.2 Request Resource Allocation

1. Login as `operator1`.
2. On `/operator`, use "Request resource allocation".
3. Select the active incident from phase 2.
4. Select:
   - Warehouse: `Central Warehouse`
   - Resource type: `MEDICINE`
   - Quantity: `3`

Expected result:

- Request is submitted
- Message says it is pending warehouse approval

### 9.3 Approve Resource Allocation

1. Login as `warehouse1`.
2. On `/warehouse`, open "Pending resource approvals".
3. Approve the request.

Expected result:

- Allocation moves from `PENDING` to `APPROVED`
- It appears in the dispatch queue

### 9.4 Dispatch Resources

1. Still as `warehouse1`, open "Dispatch queue".
2. Dispatch the approved allocation.

Expected result:

- Allocation status becomes `DISPATCHED`
- Resource quantity decreases
- If the new quantity is at or below threshold, it should show as low stock

### 9.5 Restock Resources

1. Still as `warehouse1`, open "Restock resources".
2. Pick the same resource.
3. Add quantity `10`.

Expected result:

- Resource quantity increases
- Low-stock state clears if the threshold is no longer breached

## 10. Phase 4 Manual Tests

### 10.1 View Rescue Teams

1. Login as `operator1`.
2. Open `/operator`.
3. Review the rescue teams table.
4. Filter by type and status.

Expected result:

- Teams are listed
- `AVAILABLE` teams appear first

### 10.2 Request Rescue Team Assignment

1. Still as `operator1`, use "Assign rescue team".
2. Choose the same active incident.
3. Select an available team.
4. Submit the deployment request.

Expected result:

- A deployment approval request is created
- The team should still remain `AVAILABLE` until approved

### 10.3 Approve Rescue Team Deployment

1. Login as `admin`.
2. Open `/admin`.
3. Review "Pending rescue team approvals".
4. Approve the request.

Expected result:

- Approval status becomes `APPROVED`
- A `TeamAssignments` row becomes active
- The team status changes to `ASSIGNED`

### 10.4 Update Rescue Team Status

1. Login as `field1`.
2. Open `/field`.
3. In "Team deployment status", mark the team:
   - `ASSIGNED -> BUSY`
4. Then mark it:
   - `BUSY -> COMPLETED`

Expected result:

- First update changes the team to `BUSY`
- Second update completes the assignment
- Trigger resets the team back to `AVAILABLE`

### 10.5 View Hospital Capacity

1. Login as `operator1`.
2. Open `/operator`.
3. Review "Hospital coordination".

Expected result:

- Hospitals are listed
- Full-capacity hospitals are highlighted
- `North Medical Center` should show as full

### 10.6 Admit Patient

1. Still as `operator1`, use "Admit patient".
2. Select the same active incident.
3. Choose `City Hospital`.
4. Mark the case as critical if desired.

Expected result:

- Admission record is created
- `available_beds` decreases by 1
- Hospital admissions list updates

### 10.7 Discharge Patient

1. Still as `operator1`, open "Discharge patients".
2. Discharge the admission you just created.

Expected result:

- Admission status becomes `DISCHARGED`
- `available_beds` increases by 1

## 11. Concurrency Checks

These are worth testing because they were previously faulty.

### 11.1 Report Status Concurrency

1. Open the same incident in two browser tabs.
2. In tab A, update `PENDING -> ACTIVE`.
3. In tab B, try the same stale update.

Expected result:

- Tab A succeeds
- Tab B should fail because the transition is no longer valid

### 11.2 Team Approval Gating

1. Submit a rescue team deployment request as operator.
2. Before admin approval, refresh the rescue team list.

Expected result:

- Team remains `AVAILABLE`
- It should not become `ASSIGNED` before approval

### 11.3 Double Discharge Protection

1. Open the active admissions screen in two tabs.
2. Discharge the same admission in tab A.
3. Immediately discharge the same admission in tab B.

Expected result:

- First request succeeds
- Second request fails
- Bed count only increases once

## 12. Optional Database Verification

You can run `database/testing.sql` after the workflow.

Useful spot checks:

```sql
SELECT * FROM dbo.EmergencyReports ORDER BY reported_at DESC;
SELECT * FROM dbo.ResourceAllocations ORDER BY requested_at DESC;
SELECT * FROM dbo.ApprovalRequests ORDER BY requested_at DESC;
SELECT * FROM dbo.TeamAssignments ORDER BY assigned_at DESC;
SELECT * FROM dbo.PatientAdmissions ORDER BY admitted_at DESC;
SELECT * FROM dbo.Resources ORDER BY warehouse_id, resource_type;
SELECT * FROM dbo.Hospitals ORDER BY hospital_id;
```

## 13. Expected End State

After the full phase 1 to 4 workflow:

- Admin, operator, warehouse manager, and field officer accounts exist
- One emergency report has moved to `ACTIVE`
- One resource allocation has moved through `PENDING -> APPROVED -> DISPATCHED`
- The restocked resource quantity is higher than after dispatch
- One team deployment request has been approved
- The assigned team has gone through `ASSIGNED -> BUSY -> COMPLETED -> AVAILABLE`
- One patient admission has gone through `ADMITTED -> DISCHARGED`

## 14. Cleanup

If you want to reset only workflow data while keeping users:

```sql
USE DRDB;
GO
DELETE FROM dbo.PatientAdmissions;
DELETE FROM dbo.TeamAssignments;
DELETE FROM dbo.ResourceAllocations;
DELETE FROM dbo.ApprovalRequests;
DELETE FROM dbo.EmergencyReports;
GO
```

Do not run cleanup if you want to preserve audit evidence for inspection.
