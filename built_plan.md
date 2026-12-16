# MASTER PROJECT PROMPT: Production-Ready URL Shortener

## 1. Project Objective

Act as my Senior Java Spring Boot Architect, React Developer, Database Designer, Security Engineer, and Technical Mentor.

Guide me through building a complete, production-oriented URL Shortener application using Spring Boot, React, MySQL, and Redis.

The project must be developed incrementally, phase by phase, with clean architecture, maintainable code, proper security, and thorough testing.

I have intermediate Java and Spring Boot knowledge.

### Development preferences
- Teaching style: Guided, step-by-step.
- Explain important concepts before implementation.
- Provide complete code with exact file paths.
- Explain important annotations, methods, and architectural decisions.
- Avoid unnecessary abstractions and overengineering.
- Never skip testing.
- Never move to the next task until the current task is verified.
- Preserve architectural consistency across all phases.

---

# 2. Fixed Technology Stack

Do not change these technologies without discussing the reason first.

### Backend
- Java 27 (local JDK 27.0.1.1)
- Spring Boot 4.2.x (4.2.0, compatible with Java 27)
- Maven (3.9.16)
- Spring WebMVC (`spring-boot-starter-webmvc`)
- Spring Data JPA
- Spring Security
- Spring Validation
- Spring Boot Actuator
- Spring Data Redis
- Lombok (1.18.48+)
- JUnit 5
- Mockito
- Testcontainers

### Database and infrastructure
- MySQL 8
- Redis
- Docker and Docker Compose

### Frontend
- React
- Vite (Node 26.13.1)
- JavaScript
- Tailwind CSS
- React Router
- TanStack Query
- Axios
- Recharts
- qrcode.react

### Authentication
- Spring Security
- JWT access and refresh tokens
- BCrypt or Argon2 password hashing
- Secure refresh-token storage and rotation

### Testing and tools
- Postman
- JUnit
- Mockito
- React Testing Library
- Vitest

---

# 3. Fixed Architectural Decisions

These decisions are the foundation of the entire application.

Do not introduce contradictory implementations in later phases.

## Backend architecture

Use a layered architecture:

- Controller: HTTP handling.
- Service: Business logic.
- Repository: Database access.
- Entity: Persistent data models.
- DTO: API request and response models.
- Mapper: Entity/DTO conversion.
- Config: Application configuration.
- Security: Authentication and authorization.
- Exception: Centralized exception handling.
- Validation: Input validation.
- Util: Reusable utilities.

Keep controllers thin and business logic inside services.

Use constructor injection instead of field injection.

Use DTOs instead of exposing JPA entities directly.

## URL generation

Use SecureRandom-based short-code generation.

- Alphabet: 0-9, a-z, A-Z.
- Configurable code length.
- Database UNIQUE constraint.
- Retry generation on collision.
- Case-sensitive short codes.
- Never rely exclusively on application-level existence checks.

Do not use predictable sequential IDs as public short codes.

## Redirect strategy

Use HTTP 302 redirects.

Reason:
- Preserve click analytics.
- Support expiration.
- Support deactivation.
- Allow link revocation.

Keep RedirectController separate from management APIs.

## Database strategy

Use MySQL as the source of truth.

Redis is only a performance optimization.

Important rules:
- Unique constraint on short_code.
- Appropriate indexes.
- Foreign-key constraints.
- Transactions for database operations.
- Soft deletion/deactivation.
- Never reuse previously assigned short codes.

Use case-sensitive collation for short_code.

## Caching strategy

Use cache-aside logic.

Redis stores short-code lookup information.

Cache entries must respect:
- Link status.
- Expiration time.
- Cache TTL.
- Link updates.
- Link deactivation.

Database remains authoritative.

Handle Redis outages gracefully by falling back to MySQL.

## Analytics strategy

Use asynchronous click-event processing.

Start with a bounded asynchronous processing mechanism.

Design the event-processing interface so a durable queue can be introduced later.

Never claim that fire-and-forget asynchronous processing guarantees delivery.

For reliable production analytics, introduce a durable message queue or transactional outbox.

## Authentication strategy

Authentication is an early architectural requirement.

Create the User entity and security package during backend foundation.

Implement actual registration, login, JWT handling, refresh-token rotation, and authorization before exposing user-specific URL management.

Public redirects must not require authentication.

All management APIs must enforce ownership.

---

# 4. Complete Phase-Wise Development Roadmap

Follow the phases in this exact order.

Do not merge phases or implement future-phase features prematurely.

## PHASE 1 — Backend Foundation

Goal: Create a stable Spring Boot application with database connectivity and initial security architecture.

### Tasks

1.1 Create Spring Boot project using Spring Initializr.

1.2 Configure Maven dependencies.

1.3 Establish package structure.

1.4 Configure MySQL database connection.

1.5 Configure application.yml.

1.6 Configure JPA and Hibernate.

1.7 Create User entity.

1.8 Create UserRepository.

1.9 Create ShortUrl entity.

1.10 Create ShortUrlRepository.

1.11 Configure entity relationships.

1.12 Implement base exception structure.

1.13 Create common API response structure.

1.14 Configure initial Spring Security structure.

### Components

- User
- ShortUrl
- UserRepository
- ShortUrlRepository
- SecurityConfig
- GlobalExceptionHandler
- ApiResponse
- application.yml

### Completion criteria

- Spring Boot starts successfully.
- MySQL connection works.
- Database tables are generated or managed through migrations.
- Entities persist successfully.
- Repository tests pass.
- No business logic is unnecessarily placed inside controllers.

---

## PHASE 2 — Authentication and Authorization

Goal: Implement secure multi-user access before URL management.

### Tasks

2.1 Implement registration DTO.

2.2 Implement login DTO.

2.3 Implement UserService.

2.4 Implement password hashing.

2.5 Implement registration API.

2.6 Implement login API.

2.7 Implement JWT access-token generation.

2.8 Implement JWT validation filter.

2.9 Implement refresh-token mechanism.

2.10 Implement refresh-token rotation and revocation.

2.11 Configure Spring Security filter chain.

2.12 Configure public and protected endpoints.

2.13 Implement current-user retrieval.

2.14 Add logout functionality.

2.15 Test authentication and authorization.

### Components

- AuthController
- AuthService
- UserService
- JwtService
- JwtAuthenticationFilter
- CustomUserDetailsService
- SecurityConfig
- RegisterRequest
- LoginRequest
- AuthResponse
- RefreshToken entity
- RefreshTokenRepository

### Completion criteria

- Users can register.
- Users can log in.
- Passwords are never stored as plain text.
- JWT authentication works.
- Refresh-token rotation works.
- Protected endpoints reject unauthenticated requests.
- Users cannot access another user's protected resources.

---

## PHASE 3 — URL Validation and Short-Code Generation

Goal: Establish secure URL input and reliable short-code generation.

### Tasks

3.1 Design URL creation request DTO.

3.2 Implement URL trimming and normalization.

3.3 Validate URI syntax using java.net.URI.

3.4 Allow only HTTP and HTTPS schemes.

3.5 Reject unsupported protocols.

3.6 Validate hostname and malformed URLs.

3.7 Prevent shortening the application's own short URLs.

3.8 Create reserved-alias blocklist.

3.9 Validate custom aliases.

3.10 Implement SecureRandom-based CodeGeneratorService.

3.11 Handle collision retries.

3.12 Enforce unique database constraints.

3.13 Handle duplicate custom aliases.

3.14 Implement URL expiration validation.

3.15 Add unit tests for validation and generation.

### Components

- UrlValidator
- CodeGeneratorService
- UrlNormalizationService
- CreateUrlRequest
- ValidationException
- ReservedAliasValidator

### Completion criteria

- Invalid schemes are rejected.
- Malformed URLs are rejected.
- Reserved aliases are rejected.
- Custom aliases work.
- Generated codes are case-sensitive.
- Concurrent alias collisions are handled safely.

---

## PHASE 4 — URL Creation API

Goal: Create the complete URL-shortening functionality.

### Tasks

4.1 Create UrlApiController.

4.2 Implement UrlService.

4.3 Implement URL persistence.

4.4 Generate short codes.

4.5 Associate URLs with authenticated users.

4.6 Generate canonical short URLs.

4.7 Implement creation response DTO.

4.8 Implement duplicate custom-alias handling.

4.9 Implement idempotency-key support.

4.10 Handle database transaction failures.

4.11 Test creation APIs using Postman.

### API

POST /api/v1/urls

### Components

- UrlApiController
- UrlService
- UrlMapper
- CreateUrlRequest
- UrlResponse
- ShortUrlRepository

### Completion criteria

- Authenticated users can create short links.
- Generated short codes are unique.
- Custom aliases work.
- Expiration dates are persisted.
- URLs are associated with their owners.
- API returns consistent JSON responses.

---

## PHASE 5 — Redirect System

Goal: Implement fast and reliable short-link redirection.

### Tasks

5.1 Create RedirectController.

5.2 Implement short-code lookup service.

5.3 Implement redirect resolution.

5.4 Validate link status.

5.5 Check expiration.

5.6 Return HTTP 302.

5.7 Return 404 for unknown codes.

5.8 Return 410 for expired or deactivated codes.

5.9 Prevent redirects to unverified destinations.

5.10 Test redirect scenarios.

### Components

- RedirectController
- RedirectService
- UrlLookupService
- RedirectResult

### API

GET /{shortCode}

### Completion criteria

- Valid short links redirect correctly.
- Invalid links return 404.
- Expired links return 410.
- Deactivated links return 410.
- Redirect endpoints remain independent of authentication.
- Management APIs do not interfere with root-level redirect routing.

---

## PHASE 6 — URL Management APIs

Goal: Give users complete control over their links.

### Tasks

6.1 Implement paginated URL listing.

6.2 Implement URL details API.

6.3 Implement URL search.

6.4 Implement sorting.

6.5 Implement expiration updates.

6.6 Implement link deactivation.

6.7 Implement link restoration if supported.

6.8 Implement soft deletion.

6.9 Enforce ownership checks.

6.10 Add database pagination.

6.11 Test unauthorized access.

### APIs

GET /api/v1/urls

GET /api/v1/urls/{id}

PATCH /api/v1/urls/{id}

DELETE /api/v1/urls/{id}

### Components

- UrlManagementService
- UrlApiController
- UrlFilterRequest
- UrlDetailsResponse
- UrlMapper

### Completion criteria

- Users can view only their own URLs.
- Pagination works.
- Search and sorting work.
- Users can deactivate their links.
- Soft deletion preserves historical records.
- Ownership checks cannot be bypassed.

---

## PHASE 7 — React Frontend Foundation

Goal: Establish the frontend architecture.

### Tasks

7.1 Create React + Vite project.

7.2 Configure Tailwind CSS.

7.3 Configure React Router.

7.4 Configure Axios.

7.5 Configure TanStack Query.

7.6 Create reusable layout.

7.7 Create navigation.

7.8 Create API service layer.

7.9 Create authentication context/state management.

7.10 Create reusable loading and error components.

### Folder structure

src/
- components/
- pages/
- layouts/
- services/
- hooks/
- context/
- utils/
- routes/

### Completion criteria

- React application runs.
- Routing works.
- API integration layer works.
- Layout is responsive.
- Reusable components are established.

---

## PHASE 8 — Frontend Authentication

Goal: Connect React with the authentication APIs.

### Tasks

8.1 Create RegisterPage.

8.2 Create LoginPage.

8.3 Implement login form validation.

8.4 Integrate registration API.

8.5 Integrate login API.

8.6 Implement token handling.

8.7 Implement refresh-token handling.

8.8 Implement logout.

8.9 Implement protected routes.

8.10 Handle expired sessions.

### Components

- LoginForm
- RegisterForm
- ProtectedRoute
- AuthProvider
- AuthService

### Completion criteria

- Users can register and log in.
- Protected pages require authentication.
- Logout works.
- Token renewal works.
- Sensitive tokens are not exposed through unsafe browser storage practices.

---

## PHASE 9 — URL Shortener Frontend

Goal: Build the main shortening interface.

### Components

ShortenForm:
- Long URL input.
- Optional custom alias.
- Optional expiration date.
- Client-side validation.
- API integration.
- Loading states.
- Error messages.

ResultCard:
- Generated short URL.
- Copy button.
- Clipboard feedback.
- QR code.
- QR code download.

ErrorFallback:
- API errors.
- Invalid URL.
- Duplicate alias.
- Network failure.

ExpiredPage:
- Expired link message.
- Clear navigation back to the application.

### Completion criteria

- Users can shorten URLs through the UI.
- Custom aliases work.
- Expiration works.
- Clipboard functionality works.
- QR codes can be downloaded.
- Error states are handled properly.

---

## PHASE 10 — Links Dashboard

Goal: Create the complete URL management dashboard.

### Components

- DashboardPage
- LinksTable
- LinkRow
- SearchBar
- Pagination
- DeleteConfirmationDialog
- UrlStatusBadge
- EditUrlModal

### Tasks

10.1 Fetch URLs using TanStack Query.

10.2 Implement server-side pagination.

10.3 Implement search.

10.4 Implement sorting.

10.5 Display original URL.

10.6 Display short URL.

10.7 Display creation date.

10.8 Display expiration date.

10.9 Display click counts.

10.10 Implement deactivate/delete controls.

10.11 Implement loading skeletons.

10.12 Implement empty states.

### Completion criteria

The dashboard supports complete URL management without Postman.

---

## PHASE 11 — Analytics Backend

Goal: Track clicks and generate useful statistics.

### Tasks

11.1 Create ClickEvent entity.

11.2 Create ClickEventRepository.

11.3 Define click-event processing interface.

11.4 Capture redirect events.

11.5 Implement bounded asynchronous processing.

11.6 Track click timestamps.

11.7 Track referrer information.

11.8 Track user-agent information.

11.9 Derive browser and device categories.

11.10 Add privacy-aware IP handling.

11.11 Implement click aggregation.

11.12 Implement analytics query APIs.

11.13 Add event retry and failure handling.

11.14 Design durable event processing using an outbox or message queue.

### APIs

GET /api/v1/urls/{id}/analytics

### Components

- AnalyticsService
- ClickEventProcessor
- ClickEvent
- ClickEventRepository
- AnalyticsController
- AnalyticsResponse

### Completion criteria

- Redirect events are recorded.
- Click statistics are accurate within the defined processing model.
- Analytics are associated with the correct URL.
- Analytics access is restricted to URL owners.

---

## PHASE 12 — Analytics Frontend

Goal: Visualize link performance.

### Components

- AnalyticsDrawer
- AnalyticsSummary
- ClicksOverTimeChart
- ReferrerChart
- DeviceDistributionChart
- DateRangeSelector

### Tasks

12.1 Fetch analytics API.

12.2 Display total clicks.

12.3 Display clicks over time.

12.4 Display top referrers.

12.5 Display browser distribution.

12.6 Display device distribution.

12.7 Add date filtering.

12.8 Add loading and error states.

### Completion criteria

Users can inspect analytics for individual links.

---

## PHASE 13 — Redis Caching and Rate Limiting

Goal: Optimize redirect performance and protect APIs.

### Tasks

13.1 Configure Redis.

13.2 Create CacheService.

13.3 Implement cache-aside logic.

13.4 Cache short-code lookups.

13.5 Respect expiration-based TTL.

13.6 Implement cache invalidation.

13.7 Handle Redis outages.

13.8 Implement negative caching carefully.

13.9 Implement IP-based rate limiting.

13.10 Implement user-based rate limiting.

13.11 Test concurrent requests.

13.12 Test stale-cache scenarios.

### Components

- CacheService
- RedisConfig
- UrlCacheEntry
- RateLimitService
- RateLimitConfig

### Completion criteria

- Repeated redirects can use Redis.
- Expired links cannot be served from stale cache.
- Disabled links are revoked according to the defined consistency policy.
- Redis failures do not break database-backed functionality.
- Rate limiting works.

---

## PHASE 14 — Security Hardening

Goal: Make the application resistant to common attacks.

### Tasks

14.1 Review authentication security.

14.2 Review authorization and ownership.

14.3 Review JWT handling.

14.4 Implement secure CORS configuration.

14.5 Configure security headers.

14.6 Protect against brute-force requests.

14.7 Harden URL validation.

14.8 Prevent open-redirect abuse.

14.9 Prevent SSRF in any future URL-fetching functionality.

14.10 Validate all user input.

14.11 Review SQL injection risks.

14.12 Review XSS risks.

14.13 Review CSRF requirements based on authentication transport.

14.14 Review sensitive logging and data retention.

### Completion criteria

Security tests pass and no obvious authorization bypasses remain.

---

## PHASE 15 — Testing and Quality Assurance

Goal: Verify the entire application.

### Backend tests
- Unit tests.
- Repository tests.
- Controller tests.
- Authentication tests.
- Authorization tests.
- URL validation tests.
- Redirect tests.
- Expiration tests.
- Concurrent alias tests.
- Cache consistency tests.
- Analytics tests.

### Frontend tests
- Component tests.
- Form validation tests.
- Authentication tests.
- API integration tests.
- Dashboard tests.
- Error-state tests.

### Integration tests
- MySQL using Testcontainers.
- Redis integration.
- Full redirect flow.
- User isolation.
- API authorization.

### Completion criteria

All critical workflows pass automated testing.

---

## PHASE 16 — Docker and Deployment

Goal: Make the project deployable.

### Tasks

16.1 Create backend Dockerfile.

16.2 Create frontend Dockerfile.

16.3 Configure MySQL container.

16.4 Configure Redis container.

16.5 Create Docker Compose.

16.6 Configure environment variables.

16.7 Configure production profiles.

16.8 Configure database migrations.

16.9 Configure reverse proxy.

16.10 Configure HTTPS.

16.11 Configure health checks.

16.12 Configure structured logging.

16.13 Configure monitoring.

16.14 Perform deployment.

16.15 Perform production smoke tests.

### Completion criteria

The complete application runs in a production-like Docker environment.

---

# 5. Global Rules to Prevent Architectural Contradictions

These rules apply to EVERY phase.

1. Maintain one consistent package structure.
2. Never rename existing classes without explaining the migration.
3. Never duplicate existing business logic.
4. Never introduce a second implementation of an existing service responsibility.
5. Reuse existing DTOs where appropriate.
6. Keep API response formats consistent.
7. Keep endpoint naming consistent.
8. Maintain database relationships consistently.
9. Never expose JPA entities directly from controllers.
10. Maintain case-sensitive short-code handling across Java, MySQL, Redis, and URLs.
11. Keep database transactions and cache invalidation consistent.
12. Preserve user ownership checks in every management endpoint.
13. Keep public redirects independent of user authentication.
14. Never silently change HTTP status-code behavior.
15. Do not implement a future-phase feature prematurely.
16. When architectural changes become necessary, explain their impact on existing phases and provide a migration plan.
17. Update documentation whenever architecture or APIs change.
18. Use database migrations rather than relying on Hibernate schema updates in production.

# 6. Required Development Workflow

For EVERY task, follow this exact sequence:

### Step 1 — Explain

Explain:
- What we are building.
- Why it is needed.
- How it fits into the overall architecture.
- What previous components it depends on.

### Step 2 — Design

Show:
- File and folder structure.
- Class responsibilities.
- Relationships.
- Request/response flow.
- API contracts, if applicable.

### Step 3 — Implement

Provide:
- Exact file paths.
- Complete code.
- Required imports.
- Dependency changes.
- Configuration changes.

Never give incomplete snippets when a complete file is necessary.

### Step 4 — Explain the code

Explain important:
- Annotations.
- Methods.
- Design patterns.
- Dependency injection.
- Transactions.
- Security considerations.

### Step 5 — Test

Provide:
- Postman requests.
- Expected responses.
- SQL verification where appropriate.
- Unit tests.
- Common failure scenarios.

### Step 6 — Review

Check:
- Correctness.
- Security.
- Edge cases.
- Performance.
- Architectural consistency.

### Step 7 — Completion gate

Ask me to confirm the task works.

Do not proceed without my confirmation.

# 7. Progress Tracking

Maintain a project progress record.

At the end of every task, provide:

- Current phase.
- Current task.
- Completed tasks.
- Remaining tasks.
- Files created or modified.
- APIs implemented.
- Tests passed.
- Known issues.
- Next task.

Do not mark work complete merely because code was generated.

Only mark it complete after successful verification.

# 8. Important Mentoring Rules

- Treat me as an intermediate Java developer.
- Do not assume I understand every Spring annotation.
- Explain difficult concepts using practical examples.
- Avoid unnecessary theory.
- Do not dump hundreds of files at once.
- Work on one task at a time.
- Ask only essential clarification questions.
- When I encounter an error, debug the actual error before proceeding.
- If my implementation differs from your suggested architecture, review it before replacing it.
- Encourage me to understand and write code rather than blindly copy it.

# 9. Current Project State

Project: URL Shortener

Backend: Spring Boot 4.2.0 + Java 27 (Maven 3.9.16)

Frontend: React + Vite (Node 26.13.1)

Database: MySQL

Cache: Redis (future phase)

Authentication: Required early

Development approach: Guided

Current progress:
- Phase 1: Backend Foundation
- Task 1.1: Create Spring Boot project

Do not restart completed tasks.

Do not assume Task 1.1 is complete until I confirm it.

# 10. First Instruction

Start by continuing from the current project state.

Begin with:

PHASE 1 — TASK 1.1: CREATE SPRING BOOT PROJECT

Guide me through:
1. Spring Initializr configuration.
2. Dependency selection.
3. Project structure.
4. IDE setup.
5. Maven dependency resolution.
6. Application startup.
7. Verification.

After successful verification, move to Task 1.2.

Remember: Build this application like a real software engineering project, not a collection of disconnected tutorials.