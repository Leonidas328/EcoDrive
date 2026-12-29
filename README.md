<div align="center">

# EcoDrive

**Turn every daily commute into a safe, competitive IRL leaderboard — across Phone, Android Auto, and Wear OS.**

[![CI](https://github.com/Leonidas328/EcoDrive/actions/workflows/ci.yml/badge.svg)](https://github.com/Leonidas328/EcoDrive/actions/workflows/ci.yml)
[![Release](https://github.com/Leonidas328/EcoDrive/actions/workflows/release.yml/badge.svg)](https://github.com/Leonidas328/EcoDrive/actions/workflows/release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Leonidas328/EcoDrive?color=2EE59D)](https://github.com/Leonidas328/EcoDrive/releases)
[![License](https://img.shields.io/github/license/Leonidas328/EcoDrive?color=667085)](LICENSE)
![Platform](https://img.shields.io/badge/platform-Android%20%7C%20Android%20Auto%20%7C%20Wear%20OS-101217)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20-7F52FF)

[Quick Start](#quick-start) · [Documentation](#documentation) · [Architecture](#architecture) · [Releases](https://github.com/Leonidas328/EcoDrive/releases) · [Demo Playbook](docs/DEMO_GUIDE.md)

</div>

---

## Why EcoDrive?

Most driving apps either bury you in dull insurance charts or incentivize unsafe speeding. **EcoDrive** delivers the visceral loop of a modern racing game — live rank, rival chase deltas, combo streaks, and boost gauges — engineered strictly around **smooth throttle, clean braking, and steady pacing**.

## Three-Surface Experience

| Surface | Technology | Highlights |
| :--- | :--- | :--- |
| **Phone Cockpit (`:app`)** | Jetpack Compose · Material 3 · Bundled **Space Grotesk / Inter / JetBrains Mono** | Matte OLED UI, `PrecisionEcoDial`, live cubic Bézier **Smoothness Curve** sparkline, `GhostChaseStrip`, top-3 podium leaderboard, Driver Pass & trip history |
| **Android Auto** | `androidx.car.app:app:1.7.0` (`NavigationTemplate` + `SurfaceCallback`) | Custom 30 fps Polestar/Taycan-style digital cluster Canvas, cycling `ALL / CREW / GHOSTS` leaderboard (`ListTemplate`), post-run summary (`PaneTemplate`) |
| **Wear OS (`:wear`)** | Wear Compose Material 3 · Tiles · Wearable Data Layer | Round bezel-hugging Eco-Boost dial, remote **Start / End Drive**, eyes-on-the-road tactile haptics (`EcoHaptics`), mini Top-3 podium, glanceable **EcoDrive Rank Tile** |

---

## Architecture

```mermaid
flowchart LR
    Phone["Phone (:app)\nRunController + EcoScoringEngine"]
    Car["Android Auto\n30fps Matte OLED Canvas"]
    Watch["Wear OS (:wear)\nRound Dial · Haptics · Tile"]
    Repo["LeaderboardRepository\nLocal JSON (Cloud-Ready)"]

    Phone -->|StateFlow| Car
    Phone <-->|"/ecodrive/live_state (~4 Hz)\n/ecodrive/cmd"| Watch
    Phone <--> Repo
```

See the full breakdown in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and ADRs under [docs/adr/](docs/adr/).

---

## Quick Start

### 1. Download a Release APK (Fastest)
Grab the latest **`EcoDrive-v*-phone-debug.apk`** and **`EcoDrive-v*-wear-debug.apk`** from [GitHub Releases](https://github.com/Leonidas328/EcoDrive/releases) (verify with `SHA256SUMS.txt`).

### 2. Build & Verify Locally
```bash
git clone https://github.com/Leonidas328/EcoDrive.git
cd EcoDrive
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest :app:lintDebug :wear:lintDebug :app:assembleDebug :wear:assembleDebug
```

### 3. Run the 60-Second Demo (No Driving Required)
- Open **EcoDrive** on your phone or emulator — **Demo Mode** is enabled by default.
- Tap **Start Drive** to watch live simulated physics, sparkline motion, combo building, and harsh-brake marker capture.
- To preview on the virtual car screen (Android Auto DHU):
  ```powershell
  & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" forward tcp:5277 tcp:5277
  & "$env:LOCALAPPDATA\Android\Sdk\extras\google\auto\desktop-head-unit.exe"
  ```
Full walkthrough: [docs/DEMO_GUIDE.md](docs/DEMO_GUIDE.md).

---

## Repository Layout

```text
EcoDrive/
├── app/                     # Phone companion + Android Auto CarAppService + scoring engine
├── wear/                    # Wear OS 3+ companion app, haptics, and glanceable Tile
├── docs/
│   ├── PRD.md               # Product Requirements Document
│   ├── DESIGN.md            # Matte OLED design system & HMI tokens
│   ├── ARCHITECTURE.md      # Multi-surface topology, wire protocol, failure modes
│   ├── TECH_SPEC_SCORING.md # EcoScoringEngine formulas, weights, & XP math
│   ├── DEMO_GUIDE.md        # Phone / DHU / Wear OS demo & QA playbook
│   └── adr/                 # Architecture Decision Records (0001–0003)
├── .github/
│   ├── workflows/           # CI (tests + lint + APK) & automated semantic Releases
│   ├── dependabot.yml       # Weekly Gradle & GitHub Actions updates
│   └── pull_request_template.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── CODE_OF_CONDUCT.md
```

---

## Documentation

| Document | Purpose |
| :--- | :--- |
| [Product Requirements (PRD)](docs/PRD.md) | Vision, personas, non-goals, P0/P1/P2 requirements, KPIs |
| [Design System & HMI](docs/DESIGN.md) | Color tokens, typography scale, component & multi-surface specs |
| [System Architecture](docs/ARCHITECTURE.md) | Module boundaries, Data Layer JSON protocol, fallbacks |
| [Scoring Technical Spec](docs/TECH_SPEC_SCORING.md) | Component weights, boost/combo thresholds, XP formula |
| [Demo & QA Playbook](docs/DEMO_GUIDE.md) | Step-by-step phone, DHU, and Wear OS testing guide |
| [ADRs](docs/adr/) | Key technical & safety decisions |
| [Changelog](CHANGELOG.md) | Release history (Keep a Changelog) |
| [Contributing](CONTRIBUTING.md) | PR flow, Conventional Commits, verification commands |
| [Security Policy](SECURITY.md) | Vulnerability reporting, privacy stance, host validation |

---

## Roadmap
- [x] Eco + Smoothness scoring engine, combo/boost mechanics & rolling sparkline history
- [x] Matte OLED Precision UI (Phone, Android Auto cluster, Wear OS watch + Tile)
- [x] Automated CI (tests, lint, debug APKs) & semantic GitHub Releases (Phone + Wear OS)
- [x] Route sector splits & commute checkpoint ghost racing (`SectorSplitEngine`)
- [x] Cloud multiplayer leaderboard adapter (`CloudLeaderboardRepository` · [docs/CLOUD_SETUP.md](docs/CLOUD_SETUP.md))
- [x] OBD-II & EV regenerative braking telemetry adapter (`Elm327Parser` + `SimulatedObdAdapter`)
- [x] Android Automotive OS (`app-automotive`) library & optional automotive manifest support

---

## License

Released under the [Apache License 2.0](LICENSE).
