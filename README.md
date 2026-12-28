# EcoDrive

[![CI](https://github.com/Leonidas328/EcoDrive/actions/workflows/ci.yml/badge.svg)](https://github.com/Leonidas328/EcoDrive/actions/workflows/ci.yml)
[![Release](https://github.com/Leonidas328/EcoDrive/actions/workflows/release.yml/badge.svg)](https://github.com/Leonidas328/EcoDrive/actions/workflows/release.yml)

Gamifying the daily commute directly from your car's dashboard — an **IRL NFS-style Eco & Smoothness leaderboard** built with the **Android for Cars App Library (`androidx.car.app:app:1.7.0`)** and **Jetpack Compose**.

## What's Built
- **Android Auto Car Screen HUD (`NavigationTemplate` + custom `SurfaceCallback` `Canvas`)**
  - High-contrast dark neon HUD: **Eco Score**, **Combo Multiplier (`x1.0–x5.0`)**, **Live Rank Card**, **Rival Gap**, **Eco-Boost Radial Gauge**, and **Smooth / Brake / Steady** telemetry bars.
  - Works smoothly at ~30 fps and respects host `visibleArea` / `stableArea` bounds.
- **In-Car IRL Leaderboard (`ListTemplate`)**
  - Filter between **ALL / CREW / GHOSTS** and tap any rival to lock them as your target ghost.
- **Post-Run Summary (`PaneTemplate`)**
  - Displays XP earned, final rank, Personal Best badge, and Eco breakdown.
- **Eco + Smoothness Scoring Engine (`EcoScoringEngine`)**
  - Rewards smooth throttle, clean braking/regen, steady pacing, and streak combos. Never rewards raw top speed.
- **Demo / DHU Simulator Mode**
  - Built-in `TelemetrySimulator` so you can test the full animated HUD in Android Auto Desktop Head Unit (DHU) or on your phone without driving.
- **Jetpack Compose Companion App**
  - **Live HUD** tab synced with the car screen, **Leaderboard** tab, and **Profile** tab with callsign/car editing and trip history.
- **Firebase-Ready Persistence**
  - Local `SharedPreferences`-backed `LocalLeaderboardRepository` with seeded rivals behind a clean `LeaderboardRepository` interface ready to swap in Firebase Firestore or Supabase.

## How to Run & Test (Android Auto DHU)
1. Open `D:\Work\EcoDrive` in **Android Studio**.
2. Sync Gradle and install the `app` debug build onto your phone/emulator.
3. On your phone, enable **Android Auto Developer Mode** and check **Unknown sources**.
4. Start the Android Auto Desktop Head Unit (DHU) from your Android SDK:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\extras\google\auto\desktop-head-unit.exe"
   ```
5. Launch **EcoDrive** on the head unit and tap **START** (Demo Mode is enabled by default).

## Roadmap / Pipeline
- [x] Eco + Smoothness scoring engine + Combo/Eco-Boost mechanics
- [x] Android Auto custom Canvas NFS HUD + Leaderboard + Run Summary screens
- [x] Jetpack Compose companion app + Local seeded rival leaderboard
- [ ] Route sector splits & commute checkpoint tracking
- [ ] Real-time ghost delta racing on saved routes
- [ ] Firebase Firestore / Supabase live multiplayer sync
- [ ] OBD-II / EV regen telemetry adapter
