# SafeRide Backend — Environment Variables

Single source of truth for every environment variable the backend reads.
Cross-referenced against `application-prod.yml`, `application-staging.yml`,
`docker-compose.yml`, and `.env.example` as of Week 8 Day 4.

## Database

| Variable | Required | Default | Notes |
|---|---|---|---|
| `DB_HOST` | prod: yes / staging: no | staging: `localhost` | Hostname of the Postgres instance. Prod uses Neon (cloud), staging/dev typically local or a container. |
| `DB_PORT` | no | `5432` | |
| `DB_NAME` | prod: yes / staging: no | staging: `saferide_staging` | |
| `DB_USERNAME` | yes | — | |
| `DB_PASSWORD` | yes | — | |
| `DB_POOL_SIZE` | no | prod: `20`, staging: `10` | HikariCP max pool size |
| `DB_POOL_MIN_IDLE` | no | prod: `5` | Not set for staging — falls back to Hikari's own default |

Prod's datasource URL includes `?sslmode=require` (Neon requires TLS) —
this is hardcoded in `application-prod.yml`, not env-configurable, since
it should never be optional in production.

## Auth / Security

| Variable | Required | Default | Notes |
|---|---|---|---|
| `SAFERIDE_JWT_SECRET` | yes (staging/prod) | dev-only fallback in `application.yml` | Must be 32+ characters (HS256 minimum). Staging/prod have **no fallback** — app fails fast at boot rather than silently running on a guessable default. |
| `SAFERIDE_MOBILE_API_KEY` | yes (staging/prod) | dev-only fallback in `application.yml` | Shared secret identifying the calling mobile app (see `ApiKeyFilter`), gates `/api/v1/auth/**` and `/api/v1/health/**` — the only endpoints with no JWT coverage. Not a per-user credential. |

## Mail (optional, non-critical)

| Variable | Required | Default | Notes |
|---|---|---|---|
| `SAFERIDE_MAIL_USERNAME` | no | blank | Gmail SMTP username. If unset, notification emails silently fail to send — `management.health.mail.enabled: false` in prod/staging means this can never affect the aggregate `/actuator/health` status. |
| `SAFERIDE_MAIL_PASSWORD` | no | blank | Gmail **app password**, not the account password. Generate via Google Account → Security → App Passwords. |

## Runtime / Deployment

| Variable | Required | Default | Notes |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | yes | — | `dev`, `staging`, or `prod`. Selects which `application-*.yml` overlays the base `application.yml`. Not itself a `saferide.*`/custom var — this is Spring Boot's own relaxed-binding convention. |
| `SERVER_PORT` | no | `8080` | Spring Boot's own relaxed-binding env var for `server.port`. Used in local Docker testing to avoid host port collisions. |

## CI/CD (GitHub Actions)

No secrets are manually configured — `build-and-push` authenticates to
GHCR using the automatically-provided `secrets.GITHUB_TOKEN`. If a future
step needs to deploy to staging/prod infrastructure directly from CI
(rather than just building and pushing the image), those credentials
will need to be added as GitHub Environment secrets at that point —
not yet required as of Day 4.

## Where these live per environment

| Environment | Source |
|---|---|
| Local dev (`./gradlew bootRun`) | `application.yml` defaults, no `.env` needed |
| Local Docker Compose | `.env` (gitignored, copy from `.env.example`) |
| Docker container run manually | `docker run -e VAR=value` flags |
| Staging (Day 5, not yet deployed) | TBD — likely platform-specific secret manager or GitHub Environment secrets |
| Production (Neon DB confirmed working) | TBD — same as staging, needs a real hosting decision first |

## Known footguns (all hit and fixed during Day 4)

- **Duplicate top-level YAML keys silently crash the app at boot**, not
  at compile time. `saferide:`, `management:`, and `app`/`saferide.jwt`
  have all been hit as duplicates across `application.yml`,
  `application-prod.yml`, and `application-staging.yml` this session.
  Always `grep -n "^keyname:" file.yml` after editing any `application-*.yml`
  to confirm exactly one match before trusting the file.
- **Postgres only applies `POSTGRES_USER`/`POSTGRES_PASSWORD` on first
  init of an empty data volume** — changing `.env` after the first
  `docker compose up` does nothing until you `docker compose down -v`
  to wipe the volume and reinitialize.
- **`.env.example` must never contain real credentials** — it's a
  tracked template file, not a gitignored secrets file. (This document
  itself was written after finding real credentials committed there.)

## External APIs

| Variable | Required | Default | Notes |
|---|---|---|---|
| `PLACES_API_KEY` | yes (staging/prod) | dev-only fallback in `application.yml` | Google Places API (New) key, IP-restricted (not app-restricted) since this backend calls Google server-side. Never shipped to the mobile client — see `PlacesService` for why. |

## Firebase Cloud Messaging (Week 15 Day 1)
- `src/main/resources/firebase-service-account.json` — Firebase service account key, gitignored. Required for push notifications; app runs fine without it (push silently disabled, logged as WARN on startup).
