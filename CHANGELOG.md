# Changelog

All notable changes to **EcoDrive** are documented in this file.
This project adheres to [Semantic Versioning](https://semver.org/) and automated releases via Conventional Commits.

## [Unreleased]

### Added
- Production documentation suite (`docs/PRD.md`, `docs/DESIGN.md`, `docs/ARCHITECTURE.md`, `docs/TECH_SPEC_SCORING.md`, `docs/DEMO_GUIDE.md`, and ADRs under `docs/adr/`).
- Governance files (`CONTRIBUTING.md`, `SECURITY.md`, `CODE_OF_CONDUCT.md`, `CHANGELOG.md`).

## [0.2.0] - 2026-12-29

### Added
- **Wear OS Companion (`:wear`)**: Round matte OLED dial, quick remote (`Start`/`Finish`/`Demo`), mini Top-3 podium, distinct haptic feedback cues (`EcoHaptics`), glanceable `EcoDriveTileService`, and `WatchHudStateTest`.
- **Phone ↔ Watch Sync**: `WearSyncBridge` (~4 Hz throttled `DataClient` push) and `WearCommandListenerService` (`MessageClient` remote commands).
- **Matte OLED Precision UI Overhaul**: Bundled **Space Grotesk**, **Inter**, and **JetBrains Mono** fonts; `PrecisionEcoDial`, rolling cubic Bézier `LiveTelemetrySparkline` with harsh-brake event markers, `GhostChaseStrip`, `AvatarMonogram`, `MinimalInputRow`, and `MinimalCapsuleDock`.
- **Car Cluster Polish**: Upgraded `NfsHudSurfaceRenderer` to a Polestar/Taycan matte digital cluster.
- **CI/CD**: Extended `ci.yml` and `release.yml` to test, lint, build, and release both Phone and Wear OS APKs.

### Fixed
- Pinned `androidx.fragment:fragment-ktx:1.8.6` to resolve `InvalidFragmentVersionForActivityResult` lint error introduced transitively by `play-services-wearable`.
- Added `org.json:json:20240303` test dependency so `WatchHudStateTest` runs cleanly on the JVM.

## [0.1.1] - 2026-12-28

### Added
- Automated semantic versioning and GitHub Release publishing on pushes to `main`.
- Branch protection rules on `main` requiring `Unit Tests`, `Android Lint`, and `Build Debug APK`.

## [0.1.0] - 2026-12-28

### Added
- Initial Android + Android Auto project scaffold (`androidx.car.app:app:1.7.0`).
- `EcoScoringEngine`, `TelemetrySimulator`, `LocalLeaderboardRepository` with 7 seeded rivals, and `RunController`.
- `EcoDriveHudScreen`, `LeaderboardScreen` (single cycling ActionStrip filter button obeying `ACTIONS_CONSTRAINTS_SIMPLE`), and `RunSummaryScreen`.
- Jetpack Compose 3-tab companion phone app and unit tests (`EcoScoringEngineTest`).
