# EcoDrive — System Architecture

## 1. High-Level Topology

```mermaid
flowchart TB
    subgraph Phone["Phone Companion (:app)"]
        UI["Jetpack Compose Cockpit\n(Drive · Board · Driver)"]
        RC["RunController\n(Singleton StateFlow Hub)"]
        ENG["EcoScoringEngine\n(Pure Kotlin)"]
        SIM["TelemetrySimulator\n(Demo / DHU Mode)"]
        SENS["GPS + Linear Accel\n(Low-Pass Filtered)"]
        REPO["LeaderboardRepository\n(Local JSON · Cloud-Ready)"]
    end

    subgraph Car["Android Auto Head Unit"]
        CAS["EcoDriveCarAppService\n(NAVIGATION category)"]
        HUD["EcoDriveHudScreen\n(NavigationTemplate)"]
        SURF["NfsHudSurfaceRenderer\n(30fps Matte OLED Canvas)"]
        LB["LeaderboardScreen\n(ListTemplate)"]
        SUM["RunSummaryScreen\n(PaneTemplate)"]
    end

    subgraph Watch["Wear OS Companion (:wear)"]
        WREPO["WearStateRepository\n(DataClient + MessageClient)"]
        WUI["WearEcoDriveApp\n(Dial · Controls · Podium)"]
        HAP["EcoHaptics\n(Tactile Event Pulses)"]
        TILE["EcoDriveTileService\n(Glanceable Rank Tile)"]
    end

    SIM --> RC
    SENS --> RC
    RC <--> ENG
    RC <--> REPO
    RC -->|StateFlow| UI
    RC -->|StateFlow| HUD
    HUD --> SURF
    CAS --> HUD
    HUD --> LB
    HUD --> SUM

    RC -->|"WearSyncBridge (~4 Hz)\n/ecodrive/live_state"| WREPO
    WREPO -->|"/ecodrive/cmd\nSTART / FINISH / TOGGLE_DEMO"| RC
    WREPO --> WUI
    WUI --> HAP
    WREPO --> TILE
```

---

## 2. Module Structure

| Module | Package | Responsibility | Min SDK | Target SDK |
| :--- | :--- | :--- | :---: | :---: |
| `:app` | `com.ecodrive.app` | Phone UI, Android Auto CarAppService & Canvas cluster, scoring engine, local persistence, Wear sync bridge | 26 | 36 |
| `:wear` | `com.ecodrive.wear` | Wear Compose Material 3 watch UI, haptics, Wearable Data Layer client, glanceable Tile | 30 | 36 |

> Both modules intentionally share **`applicationId = "com.ecodrive.app"`** so Google Play Services' Wearable Data Layer binds automatically when signed with the same certificate.

---

## 3. Data Layer Wire Protocol (`:app` ↔ `:wear`)

### State Stream: `/ecodrive/live_state` (`DataClient`, urgent)
Throttled to **max ~4 Hz** (`MIN_PUSH_INTERVAL_MS = 250 ms`), bypassing the throttle immediately on `status` or `feedback` transitions.

```json
{
  "status": "ACTIVE",
  "score": 4320,
  "speedKmh": 62.5,
  "ecoBoostPct": 84.0,
  "comboMultiplier": 3.2,
  "currentRank": 4,
  "totalDrivers": 8,
  "nextRivalCallsign": "NightShift",
  "gapToNextRival": 1960,
  "feedback": "BOOST_READY",
  "feedbackLabel": "ECO BOOST",
  "isDemoMode": true,
  "callsign": "PLAYER_1",
  "updatedAtMs": 1735450000000,
  "podium": [
    { "rank": 1, "callsign": "ViperZero", "score": 9840, "isPlayer": false }
  ]
}
```

### Remote Commands: `/ecodrive/cmd` (`MessageClient`)
UTF-8 string payload sent to all connected phone nodes:
- `START` → `runController.startRun()`
- `FINISH` → `runController.finishRun()`
- `TOGGLE_DEMO` → toggles Demo / GPS mode

---

## 4. Persistence & Cloud Migration Contract

All reads/writes flow through `LeaderboardRepository`:

```kotlin
interface LeaderboardRepository {
    val profile: StateFlow<DriverProfile>
    val leaderboard: StateFlow<List<LeaderboardEntry>>
    val tripHistory: StateFlow<List<TripRecord>>

    fun getFilteredLeaderboard(filter: LeaderboardFilter): List<LeaderboardEntry>
    suspend fun saveTrip(record: TripRecord)
    suspend fun updateProfile(transform: (DriverProfile) -> DriverProfile)
}
```

Swapping in **Firebase Firestore** or **Supabase** requires only a new implementation wired inside `EcoDriveApplication.kt` — zero changes to Compose UI, Car screens, or Wear OS.

---

## 5. Failure Modes & Graceful Fallbacks

| Failure | Behavior |
| :--- | :--- |
| Location permission denied or GPS unavailable | `RunController.startRealTelemetry()` catches failure and falls back cleanly to `TelemetrySimulator` |
| Car host destroys `Surface` | `NfsHudSurfaceRenderer.onSurfaceDestroyed()` halts the 30 fps render loop immediately (no leaked handlers/canvas locks) |
| Watch disconnected from phone | `WearStateRepository` loads last cached snapshot from `SharedPreferences` (`DEMO STANDBY`) |
| Corrupted persisted trip JSON | `LocalLeaderboardRepository.loadTripHistory()` uses `runCatching` and defaults to `emptyList()` |
| Android Auto `ListTemplate` action limit | `LeaderboardScreen` uses a single cycling filter action (`ALL → CREW → GHOSTS`) to obey `ACTIONS_CONSTRAINTS_SIMPLE` |
