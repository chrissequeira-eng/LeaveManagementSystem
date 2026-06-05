# Leave Management System

A **Spring Cloud microservices** leave-management platform. The repository is organized as **independent Maven projects** (no root parent POM). Each module has its own `pom.xml`, IntelliJ module, and can be run separately.

## High-Level Architecture

```mermaid
flowchart TB
    Client[Browser]
    Gateway[ApiGateway_8080]
    Eureka[ServiceRegistry_8761]
    Config[ConfigServer_8888]
    Auth[AuthService_8081]
    Employee[EmployeeService_8082]
    Leave[LeaveService_planned]
    MySQL[(MySQL_authdb)]

    Client --> Gateway
    Client --> Auth
    Gateway --> Eureka
    Auth --> Eureka
    Auth --> MySQL
    Gateway --> Employee
    Gateway -.->|routes_configured| Leave
    Gateway --> Auth
    Employee --> Eureka
    Employee --> MySQL
    Employee --> Redis[(Redis)]
    Employee --> Kafka[(Kafka)]
    Leave -.-> Eureka
    Config -.->|no_config_files_yet| Services
    Gateway --> Zipkin[Zipkin_9411]
    Auth --> Zipkin
    Employee --> Zipkin
    Eureka --> Zipkin
    Config --> Zipkin
```

**Current maturity:** **Auth Service** and **Employee Service** are implemented domain services. **Leave Service** is still a gateway route placeholder only. Infrastructure apps (Eureka, Config Server, API Gateway) are runnable; Config Server has no shared property files yet.

## Repository Layout

| Path | Role | Status |
|------|------|--------|
| [`Infrastructure/ServiceRegistery`](Infrastructure/ServiceRegistery) | Netflix Eureka server | Runnable skeleton |
| [`Infrastructure/ConfigServer`](Infrastructure/ConfigServer) | Spring Cloud Config (native profile) | Runnable skeleton; no `classpath:/config` YAML files yet |
| [`Infrastructure/ApiGateway`](Infrastructure/ApiGateway) | MVC Gateway + Eureka client + JWT cookie filter | Auth/OAuth routes; employee/leave JWT gate |
| [`shared/static`](shared/static) | Browser test UI (`index.html`, `callback.html`) | Copied into Gateway + Auth at build time |
| [`Services/AuthService`](Services/AuthService) | Authentication & user provisioning | **Fully implemented**; registers with Eureka |
| [`Services/EmployeeService`](Services/EmployeeService) | Employees, departments, hierarchy, approval chains | **Fully implemented**; registers with Eureka |
| *(planned)* Leave Service | Leave requests & approvals | Gateway route only |

There is **no** shared library module and **no** `LeaveService` folder under `Services/` yet.

## Technology Stack

| Component | Java | Spring Boot | Spring Cloud | Notes |
|-----------|------|-------------|--------------|-------|
| Auth Service | 21 | 3.3.5 | 2023.0.3 | OAuth2 client, JPA (MySQL), JJWT 0.12.6, Eureka client |
| Employee Service | 21 | 3.3.5 | 2023.0.3 | JPA (MySQL), Redis, Kafka, MapStruct, springdoc, Eureka client |
| Api Gateway | 21 | 3.3.5 | 2023.0.3 | `spring-cloud-starter-gateway-mvc` + Eureka client |
| Service Registry | 21 | 3.3.5 | 2023.0.3 | `@EnableEurekaServer` |
| Config Server | 21 | 3.3.5 | 2023.0.2 | `@EnableConfigServer`, native backend |
| Distributed tracing | — | Micrometer Tracing + Brave | — | All services export spans to **Zipkin** (`http://localhost:9411`) |

All modules use **Spring Boot 3.3.5** with **Spring Cloud 2023.0.x** for a consistent local stack.

## Service Ports & Names

| Service | `spring.application.name` | Port | Eureka |
|---------|---------------------------|------|--------|
| Service Registry | `service-registry` | **8761** | Server only (`register-with-eureka: false`) |
| API Gateway | `api-gateway` | **8080** | Client → `http://localhost:8761/eureka` |
| Config Server | `config-server` | **8888** | Not configured |
| Auth Service | `auth-service` | **8081** | Client → `http://localhost:8761/eureka` (registers as **AUTH-SERVICE**) |
| Employee Service | `employee-service` | **8082** | Client → `http://localhost:8761/eureka` (registers as **EMPLOYEE-SERVICE**) |

The API Gateway routes use `lb://AUTH-SERVICE` and `lb://EMPLOYEE-SERVICE`, which resolve via Eureka.

## Local Development — Prerequisites

- **Java 21**
- **Maven 3.9+**
- **MySQL** on `localhost:3306` with databases `authdb` and `employeedb` (created automatically if missing)
- **Google OAuth credentials** (for Auth Service login)
- **Redis** on `localhost:6379` (Employee Service — approval chain cache)
- **Kafka** on `localhost:9092` (Employee Service — events)
- **Zipkin** on `localhost:9411` (distributed tracing UI — see [Distributed tracing (Zipkin)](#distributed-tracing-zipkin))

**Redis is not required for Auth.** Auth refresh tokens and user data are stored in **MySQL**. Employee Service uses Redis for cached approval chains (5-minute TTL).

### Environment Variables (Auth Service)

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `GOOGLE_CLIENT_ID` | Yes* | — | Google OAuth client ID (*or set in `application.yml` for local dev) |
| `GOOGLE_CLIENT_SECRET` | Yes* | — | Google OAuth client secret |
| `JWT_SECRET` | No | (dev default in YAML) | HMAC secret for access JWTs and login tickets |
| `OAUTH2_PUBLIC_BASE_URL` | No | `http://localhost:8080` | Public base URL when behind API Gateway |
| `OAUTH2_FRONTEND_REDIRECT_URL` | No | `/callback.html` | Post-login page (relative = same port as login) |
| `AUTH_USE_COMBINED_COOKIE` | No | `true` | If `true`, sets one `auth_session` cookie (better through gateway) |
| `ACCESS_COOKIE_NAME` | No | `access_token` | Access JWT cookie name (when combined mode is off) |
| `REFRESH_COOKIE_NAME` | No | `refresh_token` | Refresh token cookie name (when combined mode is off) |

> **Security:** Move DB passwords, JWT secrets, and OAuth credentials to environment variables or a secrets manager for production. Do not commit real secrets to git.

### Environment Variables (API Gateway)

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `JWT_SECRET` | No | Same dev default as Auth | Must match Auth Service for JWT validation on employee/leave routes |
| `GATEWAY_TRUSTED_PROXIES` | No | `.*` | Regex for trusted proxies when emitting `X-Forwarded-*` headers |

### Environment Variables (all services — tracing)

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `ZIPKIN_ENDPOINT` | No | `http://localhost:9411/api/v2/spans` | Zipkin span collector URL |
| `TRACING_SAMPLE_RATE` | No | `1.0` | Fraction of requests traced (`0.0`–`1.0`; use `0.1` in production) |

## Distributed tracing (Zipkin)

Every Spring Boot module sends traces to Zipkin via **Micrometer Tracing** (Brave bridge). Log lines include `traceId` and `spanId` so you can correlate console output with the Zipkin UI.

### Start Zipkin

From the repository root:

```bash
docker compose up -d zipkin
```

Open **http://localhost:9411** to search traces. A request through the API Gateway to Auth or Employee should appear as linked spans across services.

### What gets traced

- HTTP requests (incoming and outgoing, including gateway → `lb://` routes)
- JDBC, Redis, and Kafka operations where Spring Boot observation is enabled
- Eureka and Config Server HTTP traffic

## Startup Order

1. **MySQL**, **Redis**, **Kafka**
2. **Zipkin** (port 9411) — optional but recommended for tracing
3. **Service Registry** (port 8761)
4. **Auth Service** (port 8081)
5. **Employee Service** (port 8082)
6. **API Gateway** (port 8080) — requires Eureka + Auth (+ Employee for employee routes)
7. **Config Server** (port 8888) — optional

### Running Each Module

From each module directory:

```bash
# Service Registry
cd Infrastructure/ServiceRegistery
mvn spring-boot:run

# Auth Service
cd Services/AuthService
mvn spring-boot:run

# Employee Service
cd Services/EmployeeService
mvn spring-boot:run

# API Gateway
cd Infrastructure/ApiGateway
mvn spring-boot:run

# Config Server
cd Infrastructure/ConfigServer
mvn spring-boot:run
```

Or run the main application class from IntelliJ in each module.

## Authentication Overview

### Design

- **Primary login:** Google OAuth2 (Spring Security OAuth2 client)
- **Browser auth:** HttpOnly cookies (not `Authorization: Bearer`)
  - **`access_token`** — short-lived JWT (default 15 minutes)
  - **`refresh_token`** — opaque UUID stored in MySQL (`refresh_tokens` table)
  - **`auth_session`** — optional combined cookie (access + refresh inside one cookie; default **on** for gateway use)
- **API protection:** `CookieJwtAuthenticationFilter` reads the access JWT from cookies
- **Refresh / logout:** `refresh_token` validated against MySQL; rotation on refresh

### Google OAuth — Authorized redirect URIs

Register **both** in [Google Cloud Console](https://console.cloud.google.com/) → APIs & Services → Credentials → your OAuth client → **Authorized redirect URIs**:

| Access path | Redirect URI |
|-------------|----------------|
| Direct (port 8081) | `http://localhost:8081/login/oauth2/code/google` |
| API Gateway (port 8080) | `http://localhost:8080/login/oauth2/code/google` |

### Login flow (especially via API Gateway)

OAuth and cookie setting are split so the gateway does not drop `Set-Cookie` on the OAuth redirect response.

```mermaid
sequenceDiagram
    participant Browser
    participant Gateway as API Gateway :8080
    participant Auth as Auth Service :8081
    participant Google

    Browser->>Gateway: GET /api/auth/google
    Gateway->>Auth: proxy
    Auth-->>Browser: redirect /oauth2/authorization/google
    Browser->>Gateway: OAuth start
    Gateway->>Auth: proxy
    Auth-->>Browser: redirect to Google
    Browser->>Google: consent
    Google-->>Browser: redirect /login/oauth2/code/google
    Browser->>Gateway: callback
    Gateway->>Auth: proxy (X-Forwarded-* = :8080)
    Note over Auth: Store tokens in HTTP session + signed login ticket
    Auth-->>Browser: redirect /api/auth/establish-session?ticket=...
    Browser->>Gateway: establish-session
    Gateway->>Auth: proxy (JSESSIONID + ticket)
    Note over Auth: Set auth cookies (200 HTML response)
    Auth-->>Browser: Set-Cookie + redirect to /callback.html
    Browser->>Gateway: GET /api/auth/status or /hello
    Gateway->>Auth: proxy (cookies forwarded)
```

**Important:** Use **one port** for the whole flow. Do not start login on `8080` and call APIs on `8081` (or vice versa) — cookies are not shared across ports.

### Testing Auth

| Mode | Base URL | Notes |
|------|----------|--------|
| **Recommended** | `http://localhost:8080` | Full flow through gateway; use `index.html` test UI |
| Direct | `http://localhost:8081` | Bypass gateway; useful for debugging Auth Service only |

Static test UI (source: [`shared/static`](shared/static)): `http://localhost:8080/index.html` · Callback: `callback.html`

After login, verify:

1. **GET** `/api/auth/status` → `"authenticated": true`
2. **GET** `/api/auth/hello` → `"Authenticated Successfully"`
3. DevTools → Application → Cookies → expect `auth_session` and/or `access_token` + `refresh_token` on the same port you used to log in

## Auth Service — REST API

**Base package:** `com.leavemanagementsystem.authservice`

| Method | Path | Auth | Behavior |
|--------|------|------|----------|
| GET | `/api/auth/google` | Public | Redirect to Google OAuth |
| GET | `/api/auth/establish-session` | Public | Consumes login `ticket`, sets auth cookies, returns HTML that redirects to callback |
| GET | `/api/auth/status` | Public | Returns `{ authenticated, cookieNames, ... }` for debugging |
| POST | `/api/auth/refresh` | Public | Rotate refresh token (MySQL), issue new access JWT |
| POST | `/api/auth/logout` | Public | Revoke refresh token, clear cookies |
| GET | `/api/auth/hello` | Required | Protected smoke test |

### Data model (MySQL)

| Table | Purpose |
|-------|---------|
| `users` | `id`, `email`, `googleId`, `enabled`, `roles` |
| `refresh_tokens` | `token` (UUID), `email`, `expiresAt` |

JPA `ddl-auto: update` creates/updates tables on startup.

## API Gateway

### Routes

| Route ID | Path | Target |
|----------|------|--------|
| `employee-service` | `/api/employees/**` | `lb://EMPLOYEE-SERVICE` |
| `leave-service` | `/api/leaves/**` | `lb://LEAVE-SERVICE` (not implemented) |
| `auth-service` | `/api/auth/**` | `lb://AUTH-SERVICE` |
| `auth-oauth2` | `/oauth2/**` | `lb://AUTH-SERVICE` |
| `auth-oauth2-callback` | `/login/oauth2/**` | `lb://AUTH-SERVICE` |
| *(local static)* | `/index.html`, `/callback.html`, `/` | Served from API Gateway classpath (`shared/static` at build) |

### Gateway ↔ Auth integration

Configured in `Infrastructure/ApiGateway` and `Services/AuthService`:

| Component | Location | Purpose |
|-----------|----------|---------|
| Forwarded headers | `application.yml` (`trusted-proxies`, `x-forwarded-request-headers-filter`) | Auth Service builds OAuth `redirect_uri` for port **8080** when behind gateway |
| `ForwardAuthCookiesFilter` | ApiGateway | Copies browser `Cookie` → `X-Auth-Cookie` for downstream; preserves multiple `Set-Cookie` on responses |
| `ForwardedCookieRequestFilter` | AuthService | Maps `X-Auth-Cookie` → `Cookie` so Tomcat `JSESSIONID` works on proxied requests |
| `JwtCookieValidationFilter` | ApiGateway | Validates `access_token` or `auth_session` on `/api/employees/**` and `/api/leaves/**`; adds `X-User-Id`, `X-User-Role`, `X-User-Email` |

Auth routes (`/api/auth/**`, OAuth paths) are **not** JWT-gated at the gateway; Auth Service validates cookies itself.

Employee and leave routes require a valid access JWT at the gateway. The gateway forwards identity as headers (`X-User-Id`, `X-User-Email`, `X-User-Role`); Employee Service does **not** parse JWTs itself.

## Employee Service

**Base package:** `com.leavemanagementsystem.employeeservice`  
**Port:** `8082` · **Swagger UI:** `http://localhost:8082/swagger-ui.html`

### Prerequisites

| Dependency | Purpose |
|------------|---------|
| MySQL `employeedb` | Employees, departments, closure-table hierarchy |
| Redis | Approval chain cache (TTL 300s) |
| Kafka | `user.registered` (consume), `employee.created` / `manager.changed` (produce) |
| Eureka | Discovery for API Gateway `lb://EMPLOYEE-SERVICE` |

### Environment variables

| Variable | Default | Description |
|----------|---------|-------------|
| `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DATABASE` | `localhost` / `3306` / `employeedb` | Employee DB |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `root` / `root` | DB credentials |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | `localhost` / `6379` / *(empty)* | Redis |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka brokers |

### Calling the API

| Mode | Base URL | Auth |
|------|----------|------|
| **Recommended** | `http://localhost:8080/api/employees` | Log in via gateway; gateway validates JWT and sets `X-User-*` headers |
| Direct (dev) | `http://localhost:8082/api/employees` | Send headers manually: `X-User-Id`, `X-User-Email`, `X-User-Role` |

### REST API (summary)

| Method | Path | Notes |
|--------|------|--------|
| POST/PUT/GET/DELETE | `/api/employees` | CRUD + paging; soft delete |
| GET | `/api/employees/by-user/{userId}` | Lookup by Auth `userId` (Long) |
| PUT | `/api/employees/{id}/manager` | Assign manager (closure table + Kafka event) |
| POST/PUT/GET | `/api/employees/departments` | Department CRUD + list |
| GET | `/api/employees/internal/{employeeId}/approval-chain` | Internal approval chain (cached in Redis) |

### Kafka topics (defaults)

| Topic | Direction | Purpose |
|-------|-----------|---------|
| `user.registered` | Consume | Create shell employee when Auth publishes registration *(producer in Auth not yet implemented)* |
| `employee.created` | Produce | New employee record |
| `manager.changed` | Produce | Manager assignment |

JPA `ddl-auto: update` creates/updates tables on startup (no Flyway).

## Troubleshooting

| Symptom | Likely cause | What to do |
|---------|----------------|------------|
| Google `invalid_request` / redirect URI error | Redirect URI not registered for the port you use | Add `http://localhost:8080/login/oauth2/code/google` (and/or `8081`) in Google Console |
| `/status` shows only `JSESSIONID` | `establish-session` did not set cookies | Clear cookies; log in again; confirm URL hits `/api/auth/establish-session`; restart Auth + Gateway |
| `establish_failed` on callback | Invalid/expired ticket or lost HTTP session | Complete login in one browser tab; do not mix 8080 and 8081 |
| `authenticated: false` but cookies visible | Wrong port or expired JWT | Use same origin; call **POST** `/api/auth/refresh` or log in again |
| 401 on `/api/auth/hello` | No valid `access_token` / `auth_session` | Check **GET** `/api/auth/status` first |
| Works on 8081, not 8080 | Gateway cookie/header proxy | Ensure Gateway is running and `ForwardAuthCookiesFilter` is active; use combined `auth_session` cookie |

## What Is Planned But Not Built

1. **Leave Service** — `/api/leaves/**` (gateway route + JWT filter only)
2. **Auth → Kafka `user.registered`** — Employee Service consumer is ready; Auth producer optional follow-up
3. **Centralized config** — Config Server has no property files; services use local `application.yml`
4. **Docker Compose** — Zipkin only; no bundled stack for MySQL/Eureka/Redis/Kafka
5. **Production hardening** — HTTPS-only cookies, secrets management, rate limiting, service-to-service auth

## Naming Conventions

- **Packages:** `com.leavemanagementsystem.<servicename>` (lowercase servicename segment)
- **Folders:** `Infrastructure/` vs `Services/` split
- **Note:** `ServiceRegistery` (not Registry) in module and package names
- **Config files:** `Services/AuthService/src/main/resources/application.yml` (lowercase)

## Next Steps

- Add Leave service
- Publish `user.registered` from Auth Service when users register
- Populate Config Server with shared configuration
- Add docker-compose for MySQL + Eureka
- Move OAuth/DB secrets out of committed YAML for production
#   L e a v e M a n a g e m e n t S y s t e m  
 #   L e a v e M a n a g e m e n t S y s t e m  
 #   L e a v e M a n a g e m e n t S y s t e m  
 #   L e a v e M a n a g e m e n t S y s t e m  
 