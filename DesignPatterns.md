# Design Patterns Used

This project uses a mix of **application-level** patterns (backend + frontend) and **database-level** patterns (views/triggers). Below is a catalog of the patterns that are clearly present in the codebase, with concrete examples.

## Gang of Four (GoF) patterns used

This section lists **only GoF patterns** that are evidenced in this repository (sometimes via Spring/React framework extension points).

### Builder

**Where**:

- Backend Lombok builders on entities and DTOs (e.g., `backend/src/main/java/com/disasterresponse/model/ApprovalRequest.java`, `backend/src/main/java/com/disasterresponse/model/TokenBlacklist.java`)
- DTO builders (e.g., `backend/src/main/java/com/disasterresponse/dto/response/*`)

**Why**: reduces constructor overloads and makes optional fields explicit.

### Strategy

**Where**:

- Endpoint-specific authorization expressions via `@PreAuthorize(...)` (controllers under `backend/src/main/java/com/disasterresponse/controller/`)
- Role routing decisions in the frontend via `getDefaultRouteForRole(...)` in `frontend/src/utils/roleHelpers.js`

**Why**: behavior/policy varies by role/endpoint without hard-coding a single monolithic authorization routine.

### Chain of Responsibility

**Where**:

- Spring Security filter chain configured in `backend/src/main/java/com/disasterresponse/config/SecurityConfig.java`, with `JwtAuthFilter` participating (`backend/src/main/java/com/disasterresponse/security/JwtAuthFilter.java`)
- Axios response handling is also chain-like through interceptors in `frontend/src/services/api.js`

**Why**: multiple independent request/response concerns can be applied in order.

### Adapter

**Where**:

- JWT decoding utilities adapt a raw token string into `{ token, role, userId }` in `frontend/src/utils/jwt.js`

**Why**: isolates token parsing format details from the rest of the app.

### Facade

**Where**:

- `backend/src/main/java/com/disasterresponse/security/SecurityContextHelper.java` wraps SecurityContext usage behind a small API.

**Why**: reduces duplication and hides framework-specific access patterns.

### Factory Method (framework-provided; used via `@Bean`)

**Where**:

- `@Bean` methods construct configured framework objects:
  - `SecurityConfig.passwordEncoder()` (creates a configured encoder)
  - `CorsConfig.corsFilter()` (creates a configured CORS filter)

**Why**: centralized creation and configuration of shared objects.

### Template Method (framework-provided base class)

**Where**:

- `JwtAuthFilter extends OncePerRequestFilter` and implements `doFilterInternal(...)` in `backend/src/main/java/com/disasterresponse/security/JwtAuthFilter.java`

**Why**: the framework defines the high-level algorithm (“filter once per request”), and the project supplies the specific step implementation (JWT extraction/validation/context setup).

## Backend (Spring Boot) patterns

### Model–View–Controller (MVC) / RESTful MVC

**Intent**: Separate HTTP concerns (routing, status codes, request/response shapes) from business logic and persistence.

- **Controller layer**: `backend/src/main/java/com/disasterresponse/controller/*Controller.java` (e.g., `AuthController`, `EmergencyController`, `ResourceController`).
- **Service layer**: `backend/src/main/java/com/disasterresponse/service/*Service.java` (e.g., `AuthService`, `ApprovalService`, `ResourceService`).
- **Model layer**: `backend/src/main/java/com/disasterresponse/model/*.java`

### Dependency Injection (DI) / Inversion of Control (IoC)

**Intent**: Construct and wire dependencies via the framework so components are loosely coupled and testable.

- Widespread constructor injection via Lombok `@RequiredArgsConstructor` on services/controllers (e.g., `ApprovalService`, `ResourceController`).
- Bean wiring via `@Configuration` + `@Bean` (e.g., `SecurityConfig`, `CorsConfig`).

### Repository pattern (Spring Data JPA repositories)

**Intent**: Encapsulate data access behind repository interfaces and let Spring generate implementations.

- Repositories: `backend/src/main/java/com/disasterresponse/repository/*Repository.java`
- Example: `UserRepository extends JpaRepository<User, Long>`

### Service Layer pattern

**Intent**: Centralize business rules/workflows; controllers stay thin.

- Examples: `AuthService`, `ApprovalService`, `UserService`, `EmergencyService`, `FinanceService`
- E.g., `ApprovalService.reviewRequest(...)` performs validation, state transitions, and calls downstream actions.

### Data Transfer Object (DTO) pattern

**Intent**: Stabilize the API contract and avoid exposing JPA entities directly (or leaking persistence concerns to the client).

- Request DTOs: `backend/src/main/java/com/disasterresponse/dto/request/*`
- Response DTOs: `backend/src/main/java/com/disasterresponse/dto/response/*`

### Builder pattern (Lombok builders + fluent builders)

**Intent**: Construct complex objects safely/readably, especially DTOs and entities with many optional fields.

- Lombok `@Builder` on models/DTOs (e.g., `ApprovalRequest`, `EmergencyReportResponse`, `MetricCountResponse`)
- Usage examples:
  - `ApprovalRequest.builder()...build()` in `ApprovalService`
  - `TokenBlacklist.builder().token(token).build()` in `AuthService`

### Front Controller (Spring DispatcherServlet)

**Intent**: A single entry point routes requests to controllers.

- This is implicit in Spring MVC: the app is a Spring Boot web application (`spring-boot-starter-web` in `pom.xml`), so requests flow through Spring’s dispatcher/front-controller infrastructure.

### Interceptor/Filter (Servlet filter chain) — JWT authentication

**Intent**: Apply cross-cutting request processing (auth) before requests reach controllers.

- `JwtAuthFilter extends OncePerRequestFilter` authenticates requests by extracting/validating Bearer tokens.
- Registered in `SecurityConfig` with `addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)`.

### Strategy pattern (authorization rules via pluggable expressions)

**Intent**: Express authorization rules declaratively at each endpoint.

- `@PreAuthorize(...)` on controller methods selects authorization logic per operation.
- While implemented by Spring Security, the usage pattern is “strategy-like”: each endpoint chooses the rule expression that governs it.

### Chain of Responsibility (security filter chain)

**Intent**: Multiple security filters process a request in order (each can pass along, short-circuit, or enrich context).

- Evidenced by Spring Security’s `SecurityFilterChain` configuration and `JwtAuthFilter` being inserted into it.

### Centralized Exception Handling (Exception Translator)

**Intent**: Convert exceptions into consistent HTTP responses and JSON payloads.

- `GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to 400/401/403/404/409/500 responses.

### Facade pattern (Spring SecurityContext as a simplified interface)

**Intent**: Wrap lower-level security state access behind a small helper API.

- `SecurityContextHelper` provides `getCurrentUserId()` / `getCurrentUserRole()` for controllers/services instead of duplicating SecurityContext extraction logic.

### Configuration/Factory methods (`@Bean`)

**Intent**: Construct framework-managed objects with controlled configuration (a “factory method” style).

- `SecurityConfig.passwordEncoder()` returns a configured `BCryptPasswordEncoder`.
- `CorsConfig.corsFilter()` builds and returns a configured `CorsFilter`.

## Frontend (React) patterns

### Component pattern (React UI composition)

**Intent**: Build UI from reusable components.

- Components under `frontend/src/components/`** and role pages under `frontend/src/pages/`**.

### Context Provider pattern (React Context for authentication)

**Intent**: Provide shared cross-cutting state (auth session) across the component tree.

- `frontend/src/context/AuthContext.js` uses `createContext`, `AuthProvider`, and `useAuth()`.

### Route Guard / Protected Route pattern

**Intent**: Prevent navigation to protected pages without authentication/role authorization.

- `frontend/src/components/common/PrivateRoute.js` checks auth and allowed roles and redirects accordingly.

### Service Layer / API Client wrapper

**Intent**: Keep HTTP calls out of UI components and centralize endpoint definitions.

- `frontend/src/services/api.js` is the shared Axios client.
- Capability services: `frontend/src/services/*Service.js` (e.g., `authService.js`, `resourceService.js`, `userService.js`)

### Interceptor / Middleware pattern (Axios interceptors)

**Intent**: Apply cross-cutting request/response behavior centrally (auth header injection, global 401 handling).

- Request interceptor adds `Authorization: Bearer <token>`.
- Response interceptor clears stored auth + redirects to `/login` on HTTP 401.

### Adapter pattern (JWT decoding utilities)

**Intent**: Adapt raw JWT token strings into an application-friendly auth object shape.

- `frontend/src/utils/jwt.js` parses the JWT payload and returns `{ token, role, userId }` or `null`.

## Database (SQL Server) patterns

### View-as-Read-Model (a light “CQRS-style” reporting surface)

**Intent**: Provide stable, query-friendly read projections for dashboards/reports.

- Views in `database/drdb-schema.sql`: `vw_ActiveEmergencies`, `vw_LowStockResources`, `vw_FinanceSummary`.

### Trigger-based invariant enforcement / Automation

**Intent**: Enforce critical invariants and automate side effects at the data layer.

- `trg_UpdateResourceAfterAllocation`: prevents negative inventory and updates resource quantities on dispatch.
- `trg_UpdateTeamStatus` / `trg_ResetTeamOnComplete`: synchronizes team status based on assignments.
- `trg_AuditFinancialTransaction`: writes audit log entries for transaction events.

## Notes on “framework patterns” vs “project patterns”

- Some patterns (Front Controller, Chain of Responsibility in the security pipeline) are primarily **provided by Spring**, but they’re still **used** by the project through configuration and extension points (`SecurityFilterChain`, `OncePerRequestFilter`).
- The patterns above are listed only when there is **clear evidence in the repository** (classes/files/config) rather than theoretical suitability.

