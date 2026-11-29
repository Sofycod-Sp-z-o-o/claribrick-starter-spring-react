# CLAUDE.md

Instructions for Claude Code in this repository. The Claribrick platform replaces `docs/prd.md`, `docs/infrastructure.md` and `styles/tokens.css`
with the ones of your project: read them before you build anything.

## Stack

- **Backend:** Java 21, Spring Boot 3 (Web, Security, Data JPA, Validation), Gradle (Kotlin DSL), PostgreSQL 16, Flyway, Spring Session JDBC,
  Argon2id (Spring Security `Argon2PasswordEncoder` with BouncyCastle), springdoc-openapi, JUnit 5 with Testcontainers, Spotless (google-java-format), Checkstyle.
- **Frontend:** React 18, TypeScript, Vite, React Router 6, Vitest, ESLint, Prettier. The production build is a static bundle the backend serves.
- **Tokens:** `styles/tokens.css` (Material Design 3 variables). The interface uses only these variables.
- **Run:** Docker Compose. **CI:** GitHub Actions. **Staging:** Google Cloud Run through Workload Identity Federation.

## Structure

```
backend/src/main/java/com/sofycod/starter/
  api         controllers (paths are written in full, e.g. "/api/health"), problem+json handler
  config      Spring configuration: security, properties, logging filter, static frontend, one-off tasks
  domain      entities and value types (User, Role, AuthUser)
  repository  Spring Data repositories
  service     business logic; controllers stay thin
backend/src/main/resources
  application.yml            settings, every one overridable by an environment variable
  db/migration/V1__...sql    Flyway migrations
backend/src/test/java        JUnit tests on a real PostgreSQL
frontend/src                 api (client), auth, components, pages, theme, test
styles/tokens.css            the design tokens
docs/                        api-contract.yaml, prd.md, infrastructure.md
scripts/                     lint.sh, format.sh, test.sh, check-contract.sh
```

## Conventions

- **Names:** Java packages lower-case, classes `PascalCase`, methods and fields `camelCase`, constants `UPPER_SNAKE`; tables plural `snake_case`
  (`users`), columns `snake_case`; TypeScript `camelCase`, components `PascalCase.tsx`, one component per file.
- **Layers:** `api` validates input and calls a service; `service` holds the rules and talks to the database through a repository;
  `domain` holds no logic beyond the entity itself. The frontend talks to the backend only through `src/api/client.ts`.
- **Errors:** every error is `application/problem+json` `{type, title, status, code, detail}`. Throw `ProblemException(status, title, code, detail)`
  (`api/ProblemException.java`); `ApiExceptionHandler` and the security handlers produce the body. Never return an ad-hoc error body, and never put a
  submitted value (a password) or a stack trace into `detail` or into a log. The frontend reads `ApiError.code`.
- **Logging:** JSON, one line per event, from SLF4J; `RequestIdFilter` puts `requestId` into every line of a request. Log ids and counts, never passwords,
  hashes, tokens or cookies.
- **Secrets:** never in the repository. Settings come from environment variables (`application.yml`, listed in `.env.example`).
- **Auth:** protect an endpoint by role with `@PreAuthorize("hasRole('ADMIN')")` (see `AdminController`); the signed-in user is the `Authentication`
  principal (`AuthUser`). Sessions are server-side (tables `spring_session*`), cookie HttpOnly, Secure, SameSite=Lax, 8 hours of inactivity.
- **Migrations:** Flyway, `backend/src/main/resources/db/migration/V<number>__<what_changed>.sql`. Add the next number; never edit a migration that was already
  applied somewhere. Entities are validated against the schema (`ddl-auto: validate`), so change the migration and the entity together. The backend applies
  the migrations when it starts (`RUN_MIGRATIONS_ON_START=true`).
- **Interface:** use only `var(--md-sys-color-*)`, `var(--md-sys-typescale-*)`, `var(--md-sys-shape-*)`. No colour literal in a `.tsx` or `.css` file
  (ESLint and the platform check fail on it). Support light, dark and system themes (`data-theme` on `<html>`).
- **Tests:** a change comes with a test. Backend tests use a real PostgreSQL (Testcontainers; `TEST_DATABASE_URL` selects another database).
- **Dependencies:** versions are written exactly in `backend/build.gradle.kts` and pinned by `frontend/package-lock.json`; commit the lock file with the change.
- **Contract:** `docs/api-contract.yaml` lists `/api/health` and `/api/auth/*`; they must keep working exactly as written (`scripts/check-contract.sh`).
- **No analytics.**

## Commands

| What | Command |
|---|---|
| Run everything | `docker compose up` (or `make run`) |
| Create the first administrator | `make seed` |
| Test (backend on PostgreSQL + frontend) | `scripts/test.sh` (or `make test`) |
| Lint | `scripts/lint.sh` |
| Format / check format | `scripts/format.sh` / `scripts/format.sh --check` |
| Build the backend jar | `cd backend && ./gradlew bootJar` (output `backend/build/libs/app.jar`) |
| Build the frontend bundle | `npm --prefix frontend run build` (output `frontend/dist`) |
| Build the production image | `docker build -t starter .` |
| Apply migrations | `make migrate` (they also run when the backend starts) |
| Backend only | `cd backend && DATABASE_URL=jdbc:postgresql://localhost:5432/starter ./gradlew bootRun` |

Before you commit: `scripts/lint.sh && scripts/format.sh --check && scripts/test.sh` must pass.
