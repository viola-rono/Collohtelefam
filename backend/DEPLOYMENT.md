# Telefam backend deployment

The backend is a standalone Gradle/Kotlin Ktor service in this directory. Railway is configured at the repository root to build `backend/Dockerfile`; the service listens on Railway's `PORT` and exposes `GET /api/v1/health` for health checks.

## Required runtime configuration

Before production traffic, set these Railway service variables:

- `TELEFAM_TRANSPORT_PSK_HEX`: 64-character hex transport key; it must exactly match the Android/iOS client build configuration.
- `TELEFAM_OTP_HMAC_KEY_HEX`: a stable, randomly generated 64-character hex key.
- `TELEFAM_FIELD_KEY_HEX`: a stable, randomly generated 64-character hex key.

The backend currently generates random fallback keys when these values are absent. Those fallback keys change on restart and will not match the mobile client's transport key, so production deployments must set stable values before the service is used. Do not commit key values.

Optional identity configuration: `GOOGLE_WEB_CLIENT_ID` validates Google token audience, and `APPLE_BUNDLE_ID` defaults to `com.telefam.tele.app`. Optional media path: `TELEFAM_MEDIA_SANDBOX_DIR` writes sanitized media to local disk.

## Current database limitation

The repository includes PostgreSQL migrations and a `TelefamPostgresRepository` audit sink class, but the production `main()` currently does not construct that repository, run the SQL migrations, or pass a Postgres-backed application store. Authentication, profile, contacts, privacy, and appearance state are held in the in-memory `TelefamAuthStoreAndRateLimiter`; media is also local/ephemeral unless separately stored on a persistent volume. Consequently, adding a Railway `DATABASE_URL` alone does **not** make application state durable. Do not treat this deployment as production-ready for persistent accounts until the state store, migration runner, and media storage are wired to durable services.

Once database persistence is implemented, prefer Railway's private service reference to the Postgres service's connection URL and keep it in Railway variables, never in source control.
