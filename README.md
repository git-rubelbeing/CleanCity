# CleanCity

Offline-first waste collection, sanitation service billing and operations platform for Bangladesh.

> **Project status:** Initial Android starter scaffold. This repository is not yet a complete ERP, and no production APK is available yet.

## Target architecture

- Android staff app: Kotlin, Jetpack Compose, Room/SQLite, offline-first workflows.
- Office hub: Android 10+ phone running a local Ktor API and central SQLite database.
- Office dashboard: browser-based React + TypeScript interface (planned).
- Sync: queued, retryable, idempotent synchronization when devices reconnect.
- Locale: Bangla and English, BDT (poisha-safe integer storage), Asia/Dhaka, DD-MM-YYYY.

## Current starter contents

- Minimal Android Compose application.
- Initial relational schema proposal in `database/schema.sql`.
- GitHub Actions workflow to build and publish a **debug APK artifact**.

## Not implemented yet

Room entities/DAOs and migrations, authentication/RBAC, Ktor server, sync protocol and conflict resolution, React dashboard, payment/receipt screens, complaint lifecycle, HR/fleet/inventory modules, backup/restore, automated tests, and release signing.

## Build

Push to GitHub and open **Actions → Android Debug APK → Run workflow** (or push to the main branch). Download the generated `app-debug.apk` from the workflow artifacts. This is a development build, not a Play Store/release-signed APK.

## Important data rules

- Use UUIDs for records shared across devices.
- Store money as integer poisha, never floating-point values.
- Payments are append-only; correct mistakes with reversal records.
- Give each client-created payment a unique idempotency key so retries cannot create duplicate payments.
- Never mark an event synced until the server acknowledges it.
- Keep independent backups of the office hub database.

See [Phase 1 plan](docs/phase-1-plan.md).
