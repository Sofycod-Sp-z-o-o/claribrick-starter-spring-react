# Claribrick starter: Spring Boot + React (Vite) + PostgreSQL

A starting point for a web product: a Spring Boot (Java 21) backend with sign-in and roles, a React (Vite, TypeScript) frontend with a Material Design 3 theme,
PostgreSQL, tests, CI and a deploy to Google Cloud Run (staging). MIT license. This is a GitHub **template repository**: press **Use this template**, name your repository, clone it.

## From a fresh clone to a running app (under 10 minutes)

You need Docker (with Compose). Nothing else.

```bash
git clone <your repository> && cd <your repository>
docker compose up
```

Wait until the backend log says `Started StarterApplication` (the first start builds the images and installs the frontend packages: a few minutes), then:

| What | Address |
|---|---|
| The frontend (hot reload) | http://localhost:5173 |
| The backend, serving the built bundle | http://localhost:8080 |
| Health | http://localhost:8080/api/health |
| Interactive API docs (not in production) | http://localhost:8080/api/docs |

Create the first administrator (the password is printed **once**; save it):

```bash
make seed
```

Sign in at http://localhost:5173 with `admin@example.com` (change it with `SEED_ADMIN_EMAIL`) and the printed password.

## Commands

| What | Command |
|---|---|
| Run everything | `docker compose up` (or `make run`) |
| Test (backend on a real PostgreSQL, frontend) | `scripts/test.sh` (or `make test`) |
| Lint (Spotless check, Checkstyle, ESLint, tsc) | `scripts/lint.sh` (or `make lint`) |
| Format | `scripts/format.sh`; only check: `scripts/format.sh --check` (or `make format`) |
| Create the administrator | `make seed` |
| Apply the migrations | `make migrate` (they also run by themselves when the backend starts) |

The scripts need Java 21 and Node 22 on your machine (Gradle comes with the repository: `backend/gradlew`). `scripts/test.sh` starts a throw-away PostgreSQL with
[Testcontainers](https://testcontainers.com/), so Docker must be running; set `TEST_DATABASE_URL` (see `.env.example`) to use a PostgreSQL you already have.
The tests never touch the development data.

## Database migrations

[Flyway](https://flywaydb.org/) owns the schema. The first migration (`backend/src/main/resources/db/migration/V1__users_and_sessions.sql`) creates `users` and the
Spring Session tables `spring_session` and `spring_session_attributes` (the server-side `sessions`). **It runs by itself on an empty database**: the backend applies
every pending migration when it starts, so `docker compose up` needs no manual step. To run them on their own, without serving:

```bash
make migrate     # docker compose exec backend java -jar /app/app.jar --spring.main.web-application-type=none --app.task=migrate
```

A new migration: add `V2__what_changed.sql` next to the first one and change the entity with it. Never edit a migration that was already applied. In production
set `RUN_MIGRATIONS_ON_START=false` and run the `migrate` task as a separate step before the new version gets traffic (the deploy workflow does).

## What is inside

- `backend/` Spring Boot (`api`, `config`, `domain`, `repository`, `service` under `com.sofycod.starter`), Flyway migrations, tests. Settings come from
  `application.yml`, each overridable by an environment variable (`.env.example` lists every one with a safe default).
- `frontend/` React 18 + TypeScript + Vite: routing, API client, error boundary, app bar, navigation, empty state, sign-in and 404 pages, theme switch (light, dark, system).
- `styles/tokens.css` the Material Design 3 variables (`--md-sys-color-*`, `--md-sys-typescale-*`, `--md-sys-shape-*`) for the light and the dark theme. The interface uses
  only these variables; the Claribrick platform replaces the file with the tokens of your project.
- `docs/api-contract.yaml` the API (OpenAPI 3); `docs/prd.md` and `docs/infrastructure.md` are placeholders the platform fills; `CLAUDE.md` tells Claude Code how to work here.
- `.github/workflows/ci.yml` and `deploy-staging.yml`.

The API: `GET /api/health`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/session`. Passwords are hashed with Argon2id; plain passwords are never stored or logged;
sessions live in the database; the cookie is HttpOnly, Secure, SameSite=Lax and a session ends after 8 hours of inactivity; repeated failed sign-ins from one address answer `429`.
Every error is `application/problem+json` `{type, title, status, code, detail}`. Logs are JSON, one line per event, with a request id (`X-Request-Id`).
Roles: `admin` and `user`; protect an endpoint with `@PreAuthorize("hasRole('ADMIN')")` (`GET /api/admin/ping` is the example: `403` for a `user`).

> The cookie is `Secure`. Browsers accept it on `http://localhost`; for another plain-http host set `COOKIE_SECURE=false` (never in production).
> The sign-in limit counts in memory, per process; with several instances put a shared limit (for example at the load balancer) in front.
> CSRF tokens are off on purpose: the API takes only JSON and the cookie is SameSite=Lax. Add them if you start accepting form posts.

## Production build

`docker build -t starter .` builds ONE image: the frontend is compiled to a static bundle (`npm run build`, output `frontend/dist`) and copied into the Java image at
`/app/static`; the backend serves it (with the single-page-app fallback) next to `/api`. Set `APP_ENV=production` (it hides `/api/docs`) and provide `DATABASE_URL`,
`DATABASE_USER` and `DATABASE_PASSWORD` from your secret store.

## CI

`.github/workflows/ci.yml` runs on every push and pull request: lint, test (PostgreSQL as a service), build, then `docker compose up` and the API contract over HTTP
(`scripts/check-contract.sh`: `GET /api/health` → 200 with `status`, `version`, `database`, `migration`; `POST /api/auth/login` with wrong data → 401 `invalid_credentials`;
`GET /api/auth/session` without a cookie → 401). Any failure turns the workflow red.

## Deploy to staging (Google Cloud Run)

`.github/workflows/deploy-staging.yml` publishes to Cloud Run when you start it: *Actions → Deploy to staging → Run workflow*. The Google Cloud project and the region are
**parameters** of the workflow (the inputs `project_id` and `region`, or the repository variables `GCP_PROJECT_ID` and `GCP_REGION`); no code change is needed.
There is no automatic deploy on push: the workflow runs only when you start it. The service, the migration job (`<service>-migrate`) and the image are named after the
repository (`<repository name>-staging`, unless you set `CLOUD_RUN_SERVICE`), so every project created from this template gets its own service and none of them deploys into another's.
It uses **Workload Identity Federation**: GitHub proves who it is to Google, so no key is stored. The database settings come from **Secret Manager** through `--set-secrets`;
the workflow only holds the references, never the values, and prints none. The Flyway migrations run as a Cloud Run job **before** the new revision gets traffic; a failed
migration stops the deploy. The new revision is deployed without traffic, then gets it, and the health check must answer 200, otherwise traffic goes back to the previous revision.

One-time setup in your Google Cloud project (a project, a PostgreSQL database such as Cloud SQL, Artifact Registry, Secret Manager, a Workload Identity pool with a GitHub provider
limited to your repository, a service account with the roles *Cloud Run Admin*, *Artifact Registry Writer*, *Service Account User* and *Secret Manager Secret Accessor*), then set these
**repository variables** (Settings → Secrets and variables → Actions → Variables; none of them is a secret):

| Variable | Meaning |
|---|---|
| `GCP_PROJECT_ID` | the project id (or give `project_id` when you run the workflow) |
| `GCP_REGION` | the region, default `europe-west1` |
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | `projects/<number>/locations/global/workloadIdentityPools/<pool>/providers/<provider>` |
| `GCP_SERVICE_ACCOUNT` | the service account e-mail |
| `CLOUD_RUN_SECRETS` | Secret Manager references, e.g. `DATABASE_URL=starter-staging-database-url:latest,DATABASE_USER=starter-staging-db-user:latest,DATABASE_PASSWORD=starter-staging-db-password:latest` |
| `VPC_CONNECTOR` | optional: a Serverless VPC Access connector, when the database has only a private address |
| `CLOUD_RUN_SERVICE`, `ARTIFACT_REGISTRY_REPOSITORY`, `CLOUD_RUN_PUBLIC` | optional: the service name, the registry repository (default `starter`), `false` to require Google sign-in |

### Rollback

Send the traffic back to the previous revision (the workflow log prints its name as "Previous revision"; `gcloud run revisions list --service <service> --region <region>` lists all):

```bash
gcloud run services update-traffic <service> --region <region> --to-revisions <previous-revision>=100
```

A migration is not undone by this. Write migrations that the previous revision can still run against (add columns, do not drop them in the same release); to undo one, write a
new migration (`V<n+1>__revert_...sql`) and deploy it.

## License

MIT, Copyright (c) 2026 SOFYCOD Sp. z o.o. See `LICENSE`.
