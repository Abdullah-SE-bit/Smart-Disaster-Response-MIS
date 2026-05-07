# Architecture Rationale

## Purpose and scope

This document explains **why** this codebase is structured the way it is, what constraints drove the design, and what trade-offs were made. It is written to support a university database systems project where correctness, data integrity, and role-based access control are primary concerns.

## System context (what this system is)

**Smart Disaster Response MIS** is a web application that supports disaster reporting and coordinated response across multiple operational roles:

- **ADMIN**: user administration, audit log review, system oversight
- **OPERATOR**: create/manage emergency reports, operational monitoring
- **FIELD_OFFICER**: field updates, status transitions on incidents
- **WAREHOUSE_MANAGER**: manage inventory/resources, dispatch approvals
- **FINANCE_OFFICER**: financial tracking, approvals, reporting

At a high level the system is split into:

- **Backend (Spring Boot)**: REST API, business rules, RBAC enforcement, persistence.
- **Frontend (React)**: role-specific dashboards and workflows, JWT-based session handling.
- **Database (SQL Server schema + scripts)**: strong relational integrity, reporting views, and triggers for stateful invariants.

## Primary architectural goals

- **Data integrity first**: prevent invalid states at the database layer (constraints/triggers) and at the API layer (validation + business rules).
- **Clear separation of concerns**: controllers for HTTP, services for domain logic, repositories for persistence.
- **Defense-in-depth security**: JWT authentication + RBAC at API boundaries; constraints in database to protect invariants.
- **Role-based UX**: front-end routes and dashboards that reflect responsibilities and minimize accidental access to unauthorized actions.
- **Maintainability in a semester project**: straightforward, conventional patterns (Spring Boot MVC + React Router) to reduce risk.

## Non-goals (intentional omissions)

- **No distributed microservices**: a single backend is simpler to reason about and deploy for a course project.
- **No server-side rendered UI**: React SPA is sufficient and speeds iteration on dashboards.
- **No event streaming / CQRS**: current requirements fit well into CRUD + workflow transitions.

## Repository layout rationale

The repo is organized as a multi-module workspace rather than a single mixed project:

- `backend/`: Spring Boot application source, tests, and configuration.
- `frontend/`: React application.
- `database/`: SQL Server schema, population/test scripts, and view patches.
- `pom.xml` at the root: a Maven build configured to point to `backend/src/...` to keep backend standard tooling while the repo remains a “single submission”.

This structure keeps each technology stack in its expected shape (Maven/Spring conventions; Create React App conventions) while allowing the project to be opened as one workspace.

## Backend architecture (Spring Boot)

### Why Spring Boot 3 + Java 21

The backend uses **Spring Boot 3.2** (see `pom.xml`) with **Java 21**. The rationale:

- **Standard enterprise layering** is well supported (MVC controllers, services, repositories).
- **Spring Data JPA** reduces boilerplate for relational access and mapping.
- **Spring Security** provides a robust RBAC foundation.
- **Validation** (`spring-boot-starter-validation`) supports request DTO constraints and consistent error responses.
- **Springdoc OpenAPI** enables documentation/testing via Swagger UI.

### Layering model and package responsibilities

The codebase follows a conventional layered architecture:

- **Controller layer** (`com.disasterresponse.controller`): REST endpoints and HTTP semantics (status codes, request/response mapping).
- **Service layer** (`com.disasterresponse.service`): business logic, validations beyond DTO-level checks, workflow transitions, auditing hooks.
- **Repository layer** (`com.disasterresponse.repository`): persistence operations via JPA repositories.
- **Model layer** (`com.disasterresponse.model`): JPA entities.
- **DTO layer** (`com.disasterresponse.dto.`*): request/response objects to stabilize API contracts.
- **Exception handling** (`com.disasterresponse.exception`): central conversion to JSON errors and consistent HTTP status mapping.
- **Security** (`com.disasterresponse.security` + `com.disasterresponse.config.SecurityConfig`): JWT authentication filter, token provider, and method-level authorization.

This separation is intentional:

- It keeps **HTTP concerns** from leaking into domain logic (services can be tested more easily).
- It keeps **database concerns** from leaking into controllers (repositories are injected into services).
- DTOs prevent exposing entity internals and make it easier to evolve the DB mapping without breaking clients.

### REST API design rationale

Endpoints are grouped by business capability (e.g., `/api/auth`, `/api/reports`). This matches how the UI is organized (role dashboards), and it simplifies:

- **Documentation** (OpenAPI per controller group)
- **Authorization** (method-level `@PreAuthorize` based on business action)
- **Testing** (controller tests can focus on one functional area)

### Validation and error normalization

The backend uses:

- Bean validation on DTOs (rejects malformed inputs early).
- A central exception handler (`GlobalExceptionHandler`) that maps common cases to consistent JSON:
  - 400 for validation and illegal arguments
  - 401 for authentication failures
  - 403 for authorization/AccessDenied
  - 404 for missing resources
  - 409 for conflicts (e.g., duplicate users, stock constraints)

Rationale:

- The frontend can implement **uniform error handling** per status code rather than per endpoint.
- The API behaves predictably across controllers.

### Security model: stateless JWT + RBAC

#### Why stateless JWT

The application uses stateless sessions (`SessionCreationPolicy.STATELESS`) with JWTs:

- **SPA-friendly**: a React client can store and present a token per request.
- **Scales simply**: no server session store is required.
- **Clear trust boundary**: token validation is centralized in a filter and the DB is used for user activity checks.

#### Authentication flow

- `POST /api/auth/login` is public.
- The backend validates username/password, checks user active state, and returns a signed JWT (with `sub=userId` and a `role` claim).

Rationale:

- Encoding role in the token allows fast authorization decisions.
- Re-checking user activity and role equality against DB (in the filter) prevents stale/forged claim drift from being sufficient on its own.

#### Authorization and method security

Authorization is applied primarily with **method-level annotations** such as:

- `@PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")`

Rationale:

- Authorization is attached to **business operations** rather than URL patterns alone.
- It is harder to accidentally expose a controller method by misconfiguring route matchers.

#### Token revocation: blacklist table

Logout stores tokens in a `TokenBlacklist` table and the JWT filter checks blacklist membership.

Rationale:

- Stateless JWTs otherwise cannot be “revoked” before expiry.
- A blacklist is a simple, course-appropriate compromise that supports the UC “logout” requirement.

Trade-off:

- Blacklist introduces a DB read on authenticated requests; acceptable given the scale and educational context.

### Persistence strategy: JPA + SQL Server + “validate” schema

The backend uses:

- SQL Server JDBC driver
- JPA with `spring.jpa.hibernate.ddl-auto=validate`

Rationale:

- The database schema is treated as **the source of truth**, defined in `database/drdb-schema.sql`.
- Hibernate validation ensures the entity mappings match the schema, without allowing the application to mutate production schema implicitly.

### Configuration and secrets rationale

The backend imports optional local properties files:

- `spring.config.import=optional:file:./db.properties,...`

and provides `db.properties.example` for each collaborator to create their own `db.properties` (gitignored).

Rationale:

- Prevent credentials from being committed.
- Keep onboarding simple for a team project.

## Database architecture (SQL Server)

### Why relational + constraints-heavy schema

The schema in `database/drdb-schema.sql` enforces:

- **Entity integrity** via primary keys and identity columns.
- **Referential integrity** via foreign keys.
- **Domain integrity** via check constraints (enums like roles, statuses, disaster types).
- **Business invariants** like non-negative quantities and bed count constraints.

Rationale:

- This is a database systems project: enforcing correctness in SQL is a core learning objective.
- Constraints make invalid states impossible even if a bug exists in the application layer.

### Workflow-supporting views

The schema defines views such as:

- `vw_ActiveEmergencies`: simplifies the “what still needs attention?” query into a stable read-model for dashboards.
- `vw_LowStockResources`: centralizes low-stock logic in the DB so reporting is consistent across clients.
- `vw_FinanceSummary`: provides a reporting-friendly aggregation surface for approved transactions.

Rationale:

- Views act as **semantic contracts** for analytics/reporting without forcing the app to embed complex SQL in many places.
- Views are easy to validate in a DB course setting and demonstrate good relational design.

### Triggers for stateful invariants and audit hooks

Triggers are used for invariants that are naturally enforced “at the point of change”:

- **Resource dispatch should never drive quantity below zero**: `trg_UpdateResourceAfterAllocation` prevents underflow and updates inventory when allocations move to `DISPATCHED`.
- **Automatic low stock alerts**: the same trigger writes an `AuditLog` entry when thresholds are crossed.
- **Team status propagation**: `trg_UpdateTeamStatus` syncs `RescueTeams.status` based on assignment activity and `trg_ResetTeamOnComplete` returns teams to `AVAILABLE`.
- **Financial auditing**: `trg_AuditFinancialTransaction` writes `AuditLog` records on transaction creation and approval transitions.

Rationale:

- Triggers provide **last-line-of-defense consistency** even if multiple clients or scripts modify the DB.
- For course deliverables, triggers demonstrate how DB logic can enforce process rules.

Trade-offs:

- Triggers can be harder to debug than application logic; the design keeps triggers narrowly scoped to invariants and audit events.

### Indexing strategy rationale

The schema includes targeted indexes such as:

- Composite indexes for common filtering patterns (e.g., type/severity/status on emergency reports).
- Status/time indexes to support “work queues” (e.g., approval requests by status and time).
- Timestamp indexes for audit log review and exports.

Rationale:

- The UI presents dashboards that filter/sort by these fields; the DB is tuned to support that interaction pattern.

## Frontend architecture (React)

### Why React SPA + client-side routing

The frontend uses React 18 with React Router:

- Routes map directly to **role dashboards** (e.g., `/admin`, `/operator`, `/warehouse`, `/finance`).
- A single-page app keeps navigation fast and supports dashboard-style UX.

Rationale:

- A role-based MIS is naturally “app-like” with frequent in-app transitions.
- SPA architecture works well with a REST backend and JWT auth.

### Role-gated routing as UX + security reinforcement

Routes are protected with `PrivateRoute`, which:

- Redirects unauthenticated users to `/login`.
- Redirects authenticated users to their default route if they try to access a disallowed role page.

Rationale:

- This prevents accidental exposure of UI capabilities to the wrong role.
- It complements (but does not replace) backend RBAC.

### JWT session handling and API integration

The frontend’s API layer (`frontend/src/services/api.js`) uses Axios interceptors to:

- Attach `Authorization: Bearer <token>` on every request.
- On HTTP 401, clear stored auth and redirect to `/login`.

Auth state is stored in a central context (`AuthContext`) and derived from the JWT payload (`utils/jwt.js`) to:

- Avoid trusting stale `role`/`userId` values in local storage.
- Ensure expired tokens do not keep a user “logged in”.

Rationale:

- Centralizing token logic reduces duplicated auth checks across components.
- Request/response interceptors ensure consistent behavior across all service calls.

### UI composition rationale: dashboards + capability modules

The UI is organized by “capability areas” (auth, emergency, resources, finance, admin, teams, reports). This mirrors the backend controller boundaries and reduces conceptual translation between UI actions and API endpoints.

Trade-off:

- This is not a “domain-driven frontend” with shared state machines; it is intentionally simpler and easier to deliver reliably within a semester timeline.

## Cross-cutting concerns

### Auditing and accountability

Auditing exists in both:

- **Application layer** (`AuditService`) for explicit business actions (e.g., login success, user creation).
- **Database layer** (`AuditLog` triggers) for persistence-level events (e.g., transaction approval transitions).

Rationale:

- The application can record intent and context.
- The DB can record changes even when they occur indirectly or via triggers/workflows.

### CORS and local development ergonomics

The backend is configured to allow a local frontend origin (`cors.allowed-origins=http://localhost:3000`), and the frontend uses a dev proxy to `http://localhost:8080`.

Rationale:

- This removes friction for local iteration and testing.

### “Single source of truth” for roles

Roles are defined and reused across:

- Database constraints (`CK_Users_Role`)
- Backend constants (`RoleConstants`)
- Frontend helpers (`roleHelpers.js`)

Rationale:

- Role lists are a common source of drift; keeping them explicit and centralized in each layer makes mismatches obvious.

## Key end-to-end flows (rationale-focused)

### Login → authenticated API calls

- User logs in via `/api/auth/login`, receives token with `sub` and `role`.
- Frontend stores token and derives auth details from token payload.
- Every subsequent request carries the Bearer token; backend validates token, checks blacklist, loads user active state, and sets Spring Security context.

Why this matters:

- RBAC checks are performed in a standard, testable Spring Security mechanism (`@PreAuthorize`).
- Token blacklist supports explicit logout requirements.

### Emergency reporting workflow

- Operators create reports (persisted with constrained status/type/severity values).
- Status transitions are controlled by service logic (and validated by constraints).
- Dashboards query filtered lists efficiently due to indexes on common filters.

### Resource dispatch workflow

- Allocations move through statuses, and when `DISPATCHED`, the DB trigger updates inventory and prevents negative stock.

Why this matters:

- Inventory underflow is a classic integrity bug; enforcing it at the DB layer demonstrates strong relational design.

## Architectural trade-offs and alternatives

### Why not let Hibernate create the schema?

Alternative: `ddl-auto=update/create`.

Chosen approach: `ddl-auto=validate` with explicit SQL schema scripts.

Rationale:

- Database coursework benefits from explicit SQL artifacts (constraints, triggers, views).
- Production safety: prevents accidental schema drift via application startup.

### Why use triggers at all?

Alternative: enforce everything in the service layer.

Chosen approach: triggers only for high-value invariants and audit events.

Rationale:

- Some invariants (like “never negative stock”) are best enforced where the data changes.
- Demonstrates DB-side logic as part of a database systems project.

### Why blacklist instead of refresh tokens?

Alternative: access + refresh token rotation.

Chosen approach: blacklist to support logout.

Rationale:

- Lower complexity and fewer moving parts for the project scope.

## Operational notes (how the architecture supports running the system)

- Backend expects DB credentials via `db.properties` (from `db.properties.example`).
- Frontend can target the backend via CRA proxy or `REACT_APP_API_BASE_URL`.
- The architecture is designed for local development first; deployment hardening (HTTPS required, secret management) is supported via configuration flags but is intentionally lightweight in-repo.

## Known risks and mitigations

- **Hardcoded defaults in `application.properties` (JWT secret, bootstrap admin)**: acceptable for coursework but must be externalized for real deployments.
- **Trigger complexity**: kept focused; application still performs validations to present better error messages.
- **Role drift across layers**: mitigated by explicit constants and constraints.

## Future improvements (if the project evolves)

- Replace token blacklist with refresh token rotation and short-lived access tokens.
- Centralize “status transition” rules into explicit state-machine validators per workflow.
- Add database migration tooling (Flyway/Liquibase) to formalize schema evolution.
- Add structured error model (error code + message + details) for richer frontend handling.

