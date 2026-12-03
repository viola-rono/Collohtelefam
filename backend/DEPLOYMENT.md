# Telefam backend deployment

The backend is a standalone Gradle/Kotlin Ktor service in this directory. Railway builds `backend/Dockerfile`; the service listens on Railway's `PORT` and exposes `GET /api/v1/health` as a readiness check. Health returns HTTP 200 only when PostgreSQL is reachable.

## Required runtime configuration

Set these stable Railway service variables before production traffic:

- `TELEFAM_TRANSPORT_PSK_HEX`: 64-character hex transport key; it must exactly match the Android/iOS client build configuration.
- `TELEFAM_OTP_HMAC_KEY_HEX`: a stable, randomly generated 64-character hex key.
- `TELEFAM_FIELD_KEY_HEX`: a stable, randomly generated 64-character hex key.
- `TELEFAM_DATABASE_URL`: a private Railway Postgres URI for the restricted `telefam_api_runtime` role. `DATABASE_URL` is accepted as a compatibility fallback but should not be the production runtime credential.

The backend fails startup if no PostgreSQL URL is configured. Keep keys and database credentials in Railway variables only; never commit their values. Optional identity configuration: `GOOGLE_WEB_CLIENT_ID` validates Google token audience, and `APPLE_BUNDLE_ID` defaults to `com.telefam.tele.app`.

## Production schema and legacy compatibility

The production database contains a legacy Telefam schema (`telefam_accounts`, `telefam_profiles`, `telefam_sessions`, etc.) that is not compatible with this repository's original V1–V5 migrations. Those files must **not** be run against the current production database: they expect a different set of identity and chat tables and would create conflicting parallel models.

Apply only `src/main/resources/db/migration/legacy-compatible/A1__telefam_backend_runtime_storage.sql` after creating the non-superuser, `NOBYPASSRLS` role `telefam_api_runtime`. This additive migration creates the isolated `telefam_backend` schema with `state`, `media`, `audit_logs`, and `schema_migrations` tables. It enables and forces RLS on each new table; the runtime role receives access only to the state/media tables and audit inserts. Existing legacy tables and their data are not renamed, dropped, rewritten, or imported by this rollout.

## What is durable

- Authentication users and session-token hashes, OTP challenge/cooldown state, profiles, relationships, reports, privacy/appearance settings, E2EE keys/backups, conversations, and encrypted chat payloads are stored in one transactional JSONB state snapshot. Raw access/refresh tokens are not stored; only token hashes are.
- Sanitized profile media bytes and metadata are stored separately in `telefam_backend.media` and loaded into the sanitizer cache at startup.
- Audit events are best-effort inserts into the isolated `telefam_backend.audit_logs` table; message text is never logged.
- Presence, in-process IP velocity counters, and short-window rate buckets remain ephemeral. The current state snapshot is optimized for the currently configured single API replica; do not scale the service horizontally until it is replaced with concurrency-safe normalized persistence or equivalent locking.

A successful mutating HTTP request is not acknowledged until pending state has committed to PostgreSQL. WebSocket message/receipt mutations are committed before corresponding events are sent. A database error therefore fails closed rather than acknowledging an unpersisted mutation.

## Rollout and verification

1. Verify the target is the Railway Postgres service using its private endpoint.
2. Create the restricted runtime role and set its private URI in `TELEFAM_DATABASE_URL` on the API service.
3. Apply only the legacy-compatible A1 migration as the database owner; verify the migration marker and RLS policies.
4. Run backend tests, then deploy the API. Confirm `/api/v1/health` returns HTTP 200 with `database=connected` and confirm the runtime role cannot access legacy tables.

The first deployment initializes the new backend state snapshot empty; it does not translate old legacy rows into the new runtime model. Legacy records remain intact. Since the current API store is in-memory before this release, active sessions held only in the old API process will need to authenticate again after the production restart. Existing legacy `telefam_conversations` and `telefam_messages` rows are not migrated; prior aggregate inspection found zero rows in both tables, and no message contents were inspected.
