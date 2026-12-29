# ADR 0002: Lightweight JSON Snapshot Model in `:wear`

- **Status**: Accepted
- **Date**: 2026-12-29

## Context
Adding a Wear OS companion (`:wear`) requires syncing live telemetry from the phone's `RunController`. Two options were evaluated:
1. Extract a shared Kotlin module (`:shared`) referenced by both `:app` and `:wear`.
2. Keep `:wear` standalone with a compact `WatchHudState` model decoded from the Wearable Data Layer JSON payload.

## Decision
Keep `:wear` standalone with `WatchHudState` decoded from `/ecodrive/live_state` via `DataClient`, while matching `applicationId = "com.ecodrive.app"` so Play Services binds automatically.

## Consequences
- **Positive**: Zero refactor risk to `:app`, faster incremental builds, clean decoupling between watch UI evolution and phone domain models.
- **Trade-off**: Field names in `WearSyncBridge.encodePayload` and `WatchHudState.fromJson` must stay aligned (guarded by `WatchHudStateTest`).
