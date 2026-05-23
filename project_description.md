# Project Description - Smart Disaster Response MIS

## 1) Project Overview
Smart Disaster Response MIS is a two-tier web application for disaster response operations. It provides role-based access to emergency reporting, resource logistics, team deployment, hospital coordination, financial tracking, approvals, and audit/analytics.

## 2) Architecture Overview
- **Frontend:** React SPA served by `react-scripts`, role-based routing by dashboard.
- **Backend:** Spring Boot REST API with layered architecture (controller → service → repository → database).
- **Database:** Microsoft SQL Server with a structured schema, views, and triggers to enforce domain workflows.
- **Auth/Security:** JWT-based stateless authentication with role-based access control (RBAC).

## 3) Tech Stack
**Backend**
- Java 21
- Spring Boot 3.2.0
- Spring Web (REST)
- Spring Data JPA (Hibernate)
- Spring Security (JWT + method-level RBAC)
- Spring Validation
- Spring Mail (currently disabled by default)
- Springdoc OpenAPI (Swagger UI)
- Lombok
- JJWT 0.12.3
- SQL Server JDBC driver (12.4.2.jre11)

**Frontend**
- React 18
- react-router-dom 6
- axios
- chart.js + react-chartjs-2
- tailwindcss
- react-scripts 5

**Database**
- Microsoft SQL Server

## 4) Backend Structure and Components
**Main entrypoint**
- `com.disasterresponse.DisasterResponseApplication`

**Package layout**
- `controller` – REST endpoints
- `service` – business logic
- `repository` – JPA repositories
- `model` – JPA entities
- `dto` – request/response payloads
- `config` – security, CORS, JWT, OpenAPI, bootstrap/admin
- `security` – JWT filter/provider + security helpers
- `exception` – custom exceptions + global handler
- `util` – helper utilities (roles, password policy, date utils)

### 4.1 Controllers ("@RestController" types)
**Base paths and responsibilities**
- `AuthController` – `/api/auth`
  - `POST /login`, `POST /logout` (JWT issuance + blacklist)
- `UserController` – `/api/admin/users`
  - Admin CRUD + deactivate users
- `TeamController` – `/api/teams`
  - List teams, assign teams, update status, view pending requests
- `ResourceController` – `/api/resources`
  - Inventory, allocation requests, approvals, dispatch, restock
- `EmergencyController` – `/api/reports`
  - Submit report, list reports, update report status
- `HospitalController` – `/api/hospitals`
  - Hospital capacity, admissions, discharge
- `FinanceController` – `/api/finance`
  - Donations, expenses, approvals, financial summary
- `ApprovalController` – `/api/approvals`
  - Submit, review, history
- `AuditController` – `/api/audit`
  - Audit log list + CSV export
- `PerformanceController` – `/api/performance`
  - Admin benchmark/monitoring
- `ReportingController` – endpoint-only mappings:
  - `GET /api/reports/statistics`
  - `GET /api/resources/report`
  - `GET /api/analytics/response-time`

**Other controller-type components**
- `GlobalExceptionHandler` – `@RestControllerAdvice` for centralized error mapping

### 4.2 Services
- `AuthService` – authentication + JWT lifecycle
- `UserService` – user management
- `TeamService` – team allocation and status workflows
- `ResourceService` – inventory, allocation, dispatch, restock
- `EmergencyService` – report creation and status updates
- `HospitalService` – admissions and capacity tracking
- `FinanceService` – donations, expenses, approvals, summary
- `ApprovalService` – approval workflow logic
- `AuditService` – audit log retrieval and export
- `SecurityAuditService` – security-related audit events
- `ReportingService` – analytics + aggregated reporting
- `PerformanceService` – benchmarking
- `NotificationService` – mail/notification hooks (mail disabled by default)
- `BootstrapAdminInitializer` – seeds first admin on a fresh DB

### 4.3 Security & Authentication (JWT + RBAC)
- **JWT configuration:** `JwtConfig` reads `jwt.secret`, `jwt.expiration-ms`, `jwt.issuer` from `application.properties`.
- **Token lifecycle:** `JwtTokenProvider` generates and validates tokens with `sub` (userId) and `role` claims.
- **JWT filter:** `JwtAuthFilter` extracts Bearer token, validates it, checks blacklist, and installs `Authentication` with role authorities.
- **Token blacklist:** `TokenBlacklist` table + repository blocks logged-out tokens.
- **Method-level authorization:** `@PreAuthorize` on controller methods for RBAC.
- **Security config:** `SecurityConfig` uses stateless sessions, disables CSRF, and enables RBAC with method security.
- **Access handling:** `RestAuthenticationEntryPoint` + `RestAccessDeniedHandler` for JSON errors.
- **Password policy:** `PasswordPolicyUtil` + BCrypt cost factor 12.

**Roles used in RBAC**
`ADMIN`, `OPERATOR`, `FIELD_OFFICER`, `WAREHOUSE_MANAGER`, `FINANCE_OFFICER`

### 4.4 Data Layer (JPA)
**Entities (JPA @Entity)**
- `User` → `Users`
- `Warehouse` → `Warehouses`
- `Hospital` → `Hospitals`
- `EmergencyReport` → `EmergencyReports`
- `RescueTeam` → `RescueTeams`
- `Resource` → `Resources`
- `ResourceAllocation` → `ResourceAllocations`
- `TeamAssignment` → `TeamAssignments`
- `PatientAdmission` → `PatientAdmissions`
- `Transaction` → `Transactions`
- `ApprovalRequest` → `ApprovalRequests`
- `AuditLog` → `AuditLog`
- `TokenBlacklist` → `TokenBlacklist`

**Repositories**
- `UserRepository`, `WarehouseRepository`, `HospitalRepository`, `EmergencyRepository`, `TeamRepository`
- `ResourceRepository`, `ResourceAllocationRepository`, `TeamAssignmentRepository`, `PatientAdmissionRepository`
- `TransactionRepository`, `ApprovalRepository`, `AuditLogRepository`, `TokenBlacklistRepository`

**JPA/Hibernate settings**
- `spring.jpa.hibernate.ddl-auto=validate` (schema validated, not auto-created)
- `spring.jpa.open-in-view=false`
- `spring.jpa.hibernate.naming.physical-strategy=PhysicalNamingStrategyStandardImpl`

### 4.5 DTOs (Request/Response)
**Requests**
- `LoginRequest`, `CreateUserRequest`, `UpdateUserRequest`
- `CreateReportRequest`, `UpdateStatusRequest`, `AssignTeamRequest`
- `ResourceAllocationRequest`, `RestockRequest`, `ApprovalReviewRequest`
- `AdmitPatientRequest`, `DonationRequest`, `ExpenseRequest`

**Responses**
- `AuthResponse`, `CreateUserResponse`, `UserResponse`
- `TeamResponse`, `TeamAssignmentResponse`
- `ResourceInventoryResponse`, `ResourceAllocationResponse`, `ResourceUtilizationReportResponse`
- `EmergencyReportResponse`, `IncidentStatisticsResponse`
- `HospitalCapacityResponse`, `PatientAdmissionResponse`
- `FinancialSummaryResponse`
- `PerformanceReportResponse`, `MetricCountResponse`, `ResponseTimeAnalyticsResponse`
- `ApprovalResponse`, `AuditLogResponse`

### 4.6 Configuration & Infrastructure
- `CorsConfig` – CORS for `/api/**` using `cors.allowed-origins`.
- `OpenApiConfig` – Swagger/OpenAPI UI at `/swagger-ui.html`.
- `BootstrapAdminProperties` – initial admin credentials and profile.
- `FinanceDatabaseObjectsInitializer` – ensures finance view + audit trigger exist and backfills audit rows.
- `LegacyAuthDataMigration` – migrates legacy auth tables into canonical tables.
- `DBConnection` – fallback JDBC helper that reads `db.properties`.

### 4.7 Exceptions
- Custom exceptions: `AuthenticationException`, `AuthorizationException`, `DuplicateUserException`, `ResourceNotFoundException`, `InvalidTransitionException`, `InsufficientStockException`.
- Global handling via `GlobalExceptionHandler`.

### 4.8 Tests
- JUnit tests for services (user, team, resource, hospital, finance, emergency, approval) and controller tests for emergency flows.

## 5) Database (SQL Server)
**Primary schema: `DRDB`**

**Tables**
- `Users` (roles + active flag)
- `Warehouses`
- `Hospitals`
- `EmergencyReports`
- `RescueTeams`
- `Resources`
- `ResourceAllocations`
- `TeamAssignments`
- `PatientAdmissions`
- `Transactions`
- `ApprovalRequests`
- `AuditLog`
- `TokenBlacklist`

**Key constraints & checks**
- Role checks on `Users`.
- Status/type checks on EmergencyReports, RescueTeams, ResourceAllocations, TeamAssignments, PatientAdmissions, Transactions, ApprovalRequests.
- FK relationships among reports, users, teams, resources, hospitals, and transactions.

**Indexes**
- Targeted indexes for search and filtering: emergency reports (type/severity/status), hospitals by location, team assignments by status, resource allocation by report and status, finance by date/type, audit by timestamp, etc.

**Views**
- `vw_ActiveEmergencies` – active and pending incidents
- `vw_LowStockResources` – low inventory signals
- `vw_FinanceSummary` – approved finance rollups

**Triggers**
- `trg_UpdateResourceAfterAllocation` – updates inventory after dispatch and logs low-stock audit
- `trg_UpdateTeamStatus` – syncs team status based on assignments
- `trg_ResetTeamOnComplete` – resets team status to AVAILABLE
- `trg_AuditFinancialTransaction` – audit on transaction insert/approval

## 6) Frontend (React)
**Routing and role dashboards**
- Role-based routes in `App.js` using `PrivateRoute` and `getDefaultRouteForRole`.
- Dashboards:
  - `AdminDashboard`
  - `OperatorDashboard`
  - `FieldOfficerDashboard`
  - `WarehouseManagerDashboard`
  - `FinanceOfficerDashboard`

**Context**
- `AuthContext` – JWT-based auth state, localStorage persistence
- `ThemeContext` – UI theme handling

**Components (by feature area)**
- **auth:** `LoginPage`, `LogoutButton`
- **common:** `Navbar`, `PrivateRoute`, `LoadingSpinner`, `AlertBanner`
- **admin:** `UserManagement`, `AuditLogViewer`, `PerformanceMonitor`
- **emergency:** `ReportForm`, `ReportDetail`, `IncidentsDashboard`, `EmergencyWorkspace`
- **teams:** `TeamList`, `AssignTeamModal`, `TeamApprovalPanel`, `TeamStatusUpdate`
- **resources:** `InventoryDashboard`, `RequestAllocationForm`, `ApprovalPanel`, `DispatchButton`, `RestockForm`
- **hospitals:** `HospitalCapacityView`, `AdmitPatientModal`, `DischargeButton`
- **finance:** `FinancialDashboard`, `FinancialApprovals`, `DonationForm`, `ExpenseForm`
- **approvals:** `PendingRequestsTable`, `ApprovalReviewModal`, `ApprovalHistory`
- **reports:** `IncidentStatistics`, `ResourceUtilizationReport`, `ResponseTimeAnalytics`

**Services (API clients)**
- `api.js` (axios client)
- `authService`, `userService`, `teamService`, `resourceService`, `emergencyService`, `hospitalService`, `financeService`, `approvalService`, `auditService`, `performanceService`, `reportingService`

**Utilities**
- `jwt.js` – parses JWT and checks expiration client-side
- `roleHelpers.js` – default route per role
- `chartConfig.js`, `approvalFormatters.js`, `apiErrors.js`

**Styling**
- `theme.css` plus Tailwind CSS dependency.

## 7) Runtime & Config Notes
- Backend uses `db.properties` (gitignored) for local SQL Server credentials.
- Optional `local.properties` overrides port and mail settings.
- CORS defaults to `http://localhost:3000`.
- React dev server proxies API calls to `http://localhost:8080` unless overridden by `.env.local`.

---
If you want, I can also generate a per-endpoint table or dependency diagram from the source.