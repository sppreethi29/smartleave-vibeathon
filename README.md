# SmartLeave

SmartLeave is a leave-management system for small companies. Employees can view balances, request time off, and track decisions. Managers can review requests, approve or reject them, and see employee balances.

## Features

- Employee registration and JWT login with BCrypt password hashing.
- Role-based employee and manager pages and protected backend routes.
- Personal leave balances, request totals, history, status filters, and manager comments.
- Leave application with inclusive day counts, balance checks, and overlap prevention.
- Manager approval/rejection; balances are deducted once, on approval only.
- Employee directory and manager team overview.
- Responsive layouts, loading/empty/error states, and expired-session handling.

## Architecture

```text
React + Vite browser app
        | JSON over HTTP; Authorization: Bearer <JWT>
        v
Spring Boot REST API
  controllers -> services -> Spring Data JPA repositories
        |
        v
      MySQL
```

The browser uses the backend's JSON login response and keeps the JWT in `sessionStorage` for the current browser session. Passwords are never stored in the frontend. The backend remains the authorization boundary; hiding a page in the frontend does not grant API access.

## Technology stack

- Frontend: React, Vite, JavaScript, CSS.
- Backend: Java 17, Spring Boot, Spring Security, Spring Data JPA, JWT Resource Server.
- Production schema management: Flyway migrations; Hibernate validates the resulting schema.
- Database: MySQL.
- Tests: JUnit, Spring MVC/security test support, Mockito, and an isolated in-memory H2 database for application-context tests.

## Folder structure

```text
smartleave-vibeathon/
|-- backend/
|   |-- src/main/java/com/smartleave/backend/
|   |   |-- config/       # Security, environment-based development seeding
|   |   |-- controller/   # Auth, employee, and leave REST endpoints
|   |   |-- dto/          # API request and safe response shapes
|   |   |-- model/        # JPA entities and enums
|   |   |-- repository/   # Database queries
|   |   `-- service/      # Authentication, JWT, and leave rules
|   |-- src/main/resources/
|   |   |-- application.properties
|   |   |-- application-prod.properties
|   |   `-- db/migration/ # Versioned MySQL schema migrations
|   `-- src/test/java/    # Backend unit, MVC, security, and context tests
|-- frontend/
|   |-- src/api/          # Shared JSON API client
|   |-- src/auth/         # Login, session, and authorization state
|   |-- src/components/   # Navigation, tables, feedback, icons
|   |-- src/pages/        # Login, employee, and manager pages
|   `-- package.json
`-- .gitignore
```

## Local setup

### Prerequisites

- JDK 17.
- Node.js and npm.
- MySQL with a database available to the backend.

### Backend

Set these variables in the backend process environment:

| Variable | Purpose |
|---|---|
| `DB_URL` | MySQL JDBC URL, database name, and connection options |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |
| `SMARTLEAVE_JWT_SECRET` | Base64-encoded random key; must decode to at least 32 bytes |

`application-local.properties` is a local-only override and is intentionally not included or documented with values. Do not commit it. The backend's [authentication setup](backend/README.md) explains safe key generation and optional local sample-account seeding.

From `backend/`, run:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The default API port is `8080`. For local development, the allowed browser origin defaults to `http://localhost:5173`.

Optional local-only account seeding is disabled by default. To enable it, set `SMARTLEAVE_SEED_ENABLED=true` and the six `SMARTLEAVE_SEED_*` email/password variables documented in [backend/README.md](backend/README.md). Use throwaway development credentials; the seeder is restricted to the `local` profile and must remain disabled in production.

### Frontend

From `frontend/`, run:

```powershell
npm install
npm run lint
npm run build
npm run dev
```

Vite's default URL is `http://localhost:5173`. The frontend calls `http://localhost:8080/api` by default. Set `VITE_API_BASE_URL` at build/dev time to use a different API origin, for example `https://api.example.com/api`. Frontend environment variables are visible in the built browser code; never place database passwords or JWT signing keys there.

## Environment variables

| Variable | Local | Production |
|---|---|---|
| `DB_URL` | MySQL JDBC URL | Required; use a private, TLS-enabled database endpoint |
| `DB_USERNAME` / `DB_PASSWORD` | Local database credentials | Required; use a least-privilege application account |
| `DB_MIGRATION_USERNAME` / `DB_MIGRATION_PASSWORD` | Not required locally | Required in `prod`; separate account with only the schema privileges Flyway needs |
| `SMARTLEAVE_JWT_SECRET` | Required for backend startup | Required; stable secret manager value, Base64 key decoding to at least 32 bytes |
| `SMARTLEAVE_CORS_ALLOWED_ORIGINS` | Optional; defaults to Vite origin | Required in `prod`; exact HTTPS frontend origin(s), comma-separated |
| `SERVER_PORT` | Optional; defaults to `8080` | Set to the port required by the hosting platform |
| `SPRING_PROFILES_ACTIVE` | Usually unset (defaults to `local`) | Set to `prod` to load production-safe settings |
| `SMARTLEAVE_SEED_ENABLED` | Optional, defaults to `false` | Forced off by `application-prod.properties` |
| `VITE_API_BASE_URL` | Optional; defaults to `http://localhost:8080/api` | Set at frontend build time to the public API base URL |

Generate and store the JWT key outside the repository. Do not reuse the development key in production. Do not put backend secrets in `VITE_*` variables.

## API overview

All endpoints are under `/api`. Protected routes require `Authorization: Bearer <JWT>`.

| Method | Route | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register an employee; public registration cannot assign manager role |
| `POST` | `/api/auth/login` | Public | Authenticate and return a signed JWT |
| `GET` | `/api/employees/me` | Authenticated | Read the signed-in user's safe profile and balances |
| `GET` | `/api/employees` | Manager | List employees |
| `POST` | `/api/leaves` | Employee | Submit a pending request |
| `GET` | `/api/leaves/mine` | Employee | Read the signed-in employee's own requests |
| `GET` | `/api/leaves` | Manager | Read all leave requests |
| `PUT` | `/api/leaves/{id}/approve` | Manager | Approve a pending request and deduct its balance |
| `PUT` | `/api/leaves/{id}/reject` | Manager | Reject a pending request without balance deduction |

Leave types are `ANNUAL`, `SICK`, and `CASUAL`; request states include `PENDING`, `APPROVED`, `REJECTED`, and `CANCELLED`. The request/response field definitions are maintained in the backend DTOs and should be treated as the source of truth.

## Testing

Run the complete backend suite with `.\mvnw.cmd test` from `backend/`. The full-context test uses an in-memory H2 database and does not connect to or seed the configured MySQL database.

Run frontend checks from `frontend/`:

```powershell
npm run lint
npm run build
```

The project has backend tests for registration/login, JWT roles, route authorization, leave submission, overlaps, approval/rejection, balance checks, and API responses. The complete interactive browser workflow still requires a running backend and configured test accounts; do not use production accounts or data for manual testing.

## Deployment

1. Provision a managed MySQL instance (MySQL 8-compatible), private network access where supported, TLS, backups, and an empty dedicated database (or inspect and back up the existing SmartLeave schema).
2. Back up and inspect an existing database before deployment. With the `prod` profile, Flyway creates the schema on a fresh database and applies the password-hash compatibility migration to an existing SmartLeave schema. Hibernate then validates the schema; it does not automatically alter it.
3. Deploy the backend with `SPRING_PROFILES_ACTIVE=prod` and inject `DB_URL`, the application credentials, the separate `DB_MIGRATION_USERNAME`/`DB_MIGRATION_PASSWORD`, `SMARTLEAVE_JWT_SECRET`, and `SMARTLEAVE_CORS_ALLOWED_ORIGINS` through the platform's secret/environment manager.
4. Build the frontend with `VITE_API_BASE_URL=https://<api-host>/api` and host the static `frontend/dist/` output.
5. Set CORS to the exact HTTPS frontend origin, use HTTPS for both apps, and keep development seeding disabled.

Compatible hosting patterns include a static frontend host (for example Cloudflare Pages, Netlify, or Vercel), a Java container/app host (for example Render, Railway, or a managed container service), and managed MySQL (for example AWS RDS, Google Cloud SQL, or an equivalent provider). These are options only; SmartLeave does not create accounts or deploy itself.

Google services are not required for the current feature set. For an organization already using Google Cloud, Cloud Run plus Cloud SQL for MySQL is a reasonable hosting option; Google Calendar/Workspace integration should be added only if the company explicitly needs it.

### Production configuration note

`application-prod.properties` requires the production database, separate application and migration credentials, JWT, and CORS environment variables; it disables SQL logging and account seeding and enables Flyway plus Hibernate schema validation. Flyway migrations live under `backend/src/main/resources/db/migration/`. Existing employee records that do not yet have a password hash still need a secure account-onboarding/reset process before those employees can log in; never assign a shared or hardcoded password. Review and test migrations against a disposable MySQL database and take a backup before applying them to existing data. Do not activate the `prod` profile against an unreviewed database.

## Screenshots

Screenshots are not included yet. Add genuine captures of the login, employee dashboard, leave history, manager review, and employee directory here after running the app with non-production test accounts.
