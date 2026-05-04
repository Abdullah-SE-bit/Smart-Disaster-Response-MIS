# Manual Workflow Testing Tutorial

This document explains how to manually test all six phases of the project.

Covered scope:

1. Phase 1: Authentication, logout, RBAC, user management
2. Phase 2: Emergency reporting
3. Phase 3: Resource management
4. Phase 4: Rescue team and hospital coordination
5. Phase 5: Financial management
6. Phase 6: Approval workflow and MIS reporting & analytics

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
- Window E: finance officer (open as needed for Phase 5 and 6 tests)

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

## 11. Phase 5 Manual Tests

### 11.1 Record a Donation

1. Login as `finance1`.
2. Open `/finance`.
3. In "Record donation", fill in:
   - Amount: `50000`
   - Source: `Red Crescent`
   - Link it to the active incident (if optional field present)
4. Submit.

Expected result:

- Donation is recorded
- It appears in the financial dashboard summary
- A pending financial approval request is created

### 11.2 Record an Expense

1. Still as `finance1`, use "Record expense".
2. Fill in:
   - Amount: `12000`
   - Description: `Emergency food procurement`
   - Category: `OPERATIONS`
3. Submit.

Expected result:

- Expense is recorded
- Financial summary updates to reflect the new outgoing amount
- A pending financial approval request is created

### 11.3 Approve Financial Transactions

1. Login as `admin`.
2. Open `/admin` (or stay on `/finance` if logged in as admin).
3. Open the "Financial approvals" section — visible to admin only.
4. Approve the donation and expense approval requests.

Expected result:

- Transactions move to `approved = true`
- The approved totals update in the financial dashboard

### 11.4 View Financial Dashboard

1. Login as `finance1`.
2. Open `/finance` and scroll to "Financial dashboard".
3. Review total donations, total expenses, and net balance.

Expected result:

- Approved donation amount is reflected in total donations
- Approved expense amount is reflected in total expenses
- Net balance = total donations minus total expenses

## 12. Phase 6 Manual Tests — Approval Workflow

The approval workflow (UC-22 to UC-24) is a cross-cutting system. Approval requests are created automatically when operators request resource dispatches, team deployments, or financial transactions. Approvers action them from their respective queues.

### 12.1 Unified Approval Queue (Admin)

1. Login as `admin`.
2. Open `/admin` and scroll to "Approval queue".
3. Review pending requests across all modules (resource dispatch, team deployment, financial).
4. Filter by request type using the dropdown.
5. Click "Review" on any pending request.
6. In the modal, inspect the full context (incident, resource/team/transaction details).
7. Enter remarks and click "Approve" or "Reject".

Expected result:

- The modal shows all relevant context for the request type
- After approval, the actual action executes (dispatch proceeds, team is assigned, transaction is approved)
- After rejection, the action is blocked and the requester is notified
- The request disappears from the pending queue and appears in history

### 12.2 Reject with Remarks

1. Still in the approval queue, click "Review" on another pending request.
2. Click "Reject" without entering any remarks.

Expected result:

- An inline error prevents submission — remarks are required for rejections

3. Enter a reason in the remarks field and click "Reject".

Expected result:

- Request moves to `REJECTED`
- Requester's approval history shows the rejection with the remarks

### 12.3 Self-Approval Prevention

1. Create a resource allocation request as `operator1`.
2. Login as `admin` in another window.
3. Note the request ID.
4. Now try using a test where the same user ID would attempt to review their own request.

Expected result:

- Backend returns a `403` error: "You cannot review your own approval request"

### 12.4 View Approval History (UC-24)

#### As Admin

1. Login as `admin`.
2. Scroll to "Approval history" on `/admin`.
3. All approval records across all users and types are visible.
4. Filter by status `REJECTED`.

Expected result:

- Only rejected requests are shown

5. Set a date range to narrow results.

Expected result:

- Records outside the date range are excluded

6. Confirm the table is read-only — there are no edit or delete actions.

#### As Operator

1. Login as `operator1`.
2. Scroll to "Approval history" on `/operator`.

Expected result:

- Only approval requests submitted by `operator1` are shown
- Requests submitted by other users are not visible

#### As Warehouse Manager

1. Login as `warehouse1`.
2. Scroll to "Approval history" on `/warehouse`.

Expected result:

- Resource dispatch records are visible (as approver role for this type)
- Own submitted requests are also visible

#### As Finance Officer

1. Login as `finance1`.
2. Scroll to "Approval history" on `/finance`.

Expected result:

- Financial transaction approval records submitted by `finance1` are visible

## 13. Phase 6 Manual Tests — MIS Reporting & Analytics

### 13.1 Incident Statistics Dashboard (UC-25)

1. Login as `admin`.
2. Open `/admin` and scroll to "Incident statistics dashboard".
3. Observe the four summary cards (total reports, active, critical, period).
4. Review the bar chart showing incidents by disaster type.
5. Review the pie chart showing severity distribution.

Expected result:

- Charts render data from the current month (default period)
- The bar chart lists FLOOD, EARTHQUAKE, FIRE, and OTHER type counts
- The pie chart shows CRITICAL, HIGH, MEDIUM, and LOW segments

6. Change the time period to `WEEK` and click "Apply".

Expected result:

- All charts and the location table refresh with data from the last 7 days
- Summary cards update accordingly

7. Click the `CRITICAL` segment in the pie chart.

Expected result:

- A detail records table appears below the charts
- Only records with `severity_level = CRITICAL` are shown
- The table shows report ID, location, type, severity, status, reported-at, and reporter name

8. Click the same segment again to deselect.

Expected result:

- The detail table clears or reloads with all severity levels

9. Login as `operator1` and open `/operator`.

Expected result:

- The same incident statistics panel is visible to operators as well

### 13.2 Resource Utilization Report (UC-26)

1. Login as `warehouse1`.
2. Open `/warehouse` and scroll to "Resource utilization report".
3. Review the four summary cards (total dispatched, consumed, surplus, low-stock count).
4. Review the grouped bar chart comparing dispatched vs consumed per resource type.

Expected result:

- Each resource type has two bars side by side (dispatched and consumed)
- The chart reflects data from `ResourceAllocations` with status `DISPATCHED`

5. Review the "Surplus & Waste Summary" table.

Expected result:

- Each row shows a resource type with dispatched, consumed, and surplus quantities
- Surplus is highlighted in amber if non-zero

6. Review the "Low-Stock Alerts" panel.

Expected result:

- Any resource currently below threshold is listed with its current quantity, threshold, and warehouse name
- If all stock is healthy, a green confirmation message is shown

7. Enter a specific warehouse ID in the filter field and click "Apply".

Expected result:

- All panels refresh to show data for that warehouse only

8. Clear the filter.

Expected result:

- All panels return to showing aggregate data across all warehouses

### 13.3 Response Time Analytics (UC-27)

> Note: This report requires at least one completed team assignment. Run the Phase 4 workflow first to generate data (`ASSIGNED -> BUSY -> COMPLETED`).

1. Login as `admin`.
2. Open `/admin` and scroll to "Response time analytics".
3. Review the four summary cards (resolved incidents, avg assign time, avg response time, slowest response).

Expected result:

- Cards reflect averages computed across all completed assignments

4. Review the line chart showing response time trend over time.

Expected result:

- Each point on the chart represents one day's average assign time and total response time
- Two lines are rendered: "Avg Time-to-Assign" and "Avg Total Response"

5. Review the "Summary Statistics" grid.

Expected result:

- Six metrics are shown: min/max/avg for both time-to-assign and total response time

6. Review the "Top 5 Slowest Incidents" bottleneck table.

Expected result:

- Up to 5 rows are shown, ordered by longest response time
- The first row has a red rank badge, the second has amber
- Response time is color-coded: red if over 120 min, amber if over 60 min, green otherwise

7. Filter by team type `MEDICAL` and click "Apply".

Expected result:

- All panels refresh with data scoped to medical team assignments only

8. Filter by `FIRE` and compare the averages.

Expected result:

- Different teams may show different efficiency profiles

## 14. Concurrency Checks

These are worth testing because they were previously faulty.

### 14.1 Report Status Concurrency

1. Open the same incident in two browser tabs.
2. In tab A, update `PENDING -> ACTIVE`.
3. In tab B, try the same stale update.

Expected result:

- Tab A succeeds
- Tab B should fail because the transition is no longer valid

### 14.2 Team Approval Gating

1. Submit a rescue team deployment request as operator.
2. Before admin approval, refresh the rescue team list.

Expected result:

- Team remains `AVAILABLE`
- It should not become `ASSIGNED` before approval

### 14.3 Double Discharge Protection

1. Open the active admissions screen in two tabs.
2. Discharge the same admission in tab A.
3. Immediately discharge the same admission in tab B.

Expected result:

- First request succeeds
- Second request fails
- Bed count only increases once

### 14.4 Approval Double-Review Protection

1. Open the approval queue in two admin browser tabs.
2. In tab A, approve a pending request.
3. In tab B, try to approve the same request immediately after.

Expected result:

- Tab A succeeds and the action executes
- Tab B returns an error: "Approval request has already been reviewed"

## 15. Optional Database Verification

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
SELECT * FROM dbo.Transactions ORDER BY created_at DESC;
SELECT * FROM dbo.AuditLog ORDER BY created_at DESC;
```

MIS reporting verification — confirm the views used by the analytics endpoints return data:

```sql
-- Used by UC-25 incident statistics
SELECT disaster_type, COUNT(*) AS count
FROM dbo.vw_ActiveEmergencies
GROUP BY disaster_type;

-- Used by UC-26 resource utilization
SELECT * FROM dbo.vw_LowStockResources;

-- Used by UC-27 response time
SELECT er.report_id,
       DATEDIFF(minute, er.reported_at, ta.assigned_at) AS time_to_assign,
       DATEDIFF(minute, er.reported_at, ta.completed_at) AS total_response
FROM dbo.EmergencyReports AS er
INNER JOIN dbo.TeamAssignments AS ta ON ta.report_id = er.report_id
WHERE ta.completed_at IS NOT NULL AND ta.status = 'COMPLETED';
```

## 16. Expected End State

After the full phase 1 to 6 workflow:

- Admin, operator, warehouse manager, field officer, and finance officer accounts exist
- One emergency report has moved to `ACTIVE`
- One resource allocation has moved through `PENDING -> APPROVED -> DISPATCHED`
- The restocked resource quantity is higher than after dispatch
- One team deployment request has been approved
- The assigned team has gone through `ASSIGNED -> BUSY -> COMPLETED -> AVAILABLE`
- One patient admission has gone through `ADMITTED -> DISCHARGED`
- One donation and one expense have been recorded and approved as financial transactions
- Multiple approval requests exist across types: `RESOURCE_DISPATCH`, `TEAM_DEPLOYMENT`, `FINANCIAL`
- The approval history table shows `APPROVED` and `REJECTED` records across all roles
- The incident statistics dashboard renders bar and pie charts with real data
- The resource utilization report shows dispatched vs consumed with low-stock status
- The response time analytics report shows at least one completed incident in the bottleneck table

## 17. Cleanup

If you want to reset only workflow data while keeping users:

```sql
USE DRDB;
GO
DELETE FROM dbo.PatientAdmissions;
DELETE FROM dbo.TeamAssignments;
DELETE FROM dbo.ResourceAllocations;
DELETE FROM dbo.ApprovalRequests;
DELETE FROM dbo.Transactions;
DELETE FROM dbo.EmergencyReports;
GO
```

Do not run cleanup if you want to preserve audit evidence for inspection.
