# EcoDrive — Product Requirements Document (PRD)

| Field | Value |
| :--- | :--- |
| **Status** | Active (v0.2.x) |
| **Platforms** | Android (Phone), Android Auto (Projected), Wear OS 3+ |
| **Owner** | EcoDrive Core (`Leonidas328`) |
| **Primary Goal** | Turn everyday commutes into a safe, competitive, game-like IRL leaderboard without incentivizing speeding |

---

## 1. Problem Statement
Daily commuting is repetitive and unrewarding. Existing driving apps either:
- Present dry insurance telemetry spreadsheets that users ignore, **or**
- Gamify *speed / lap times*, which is unsafe and illegal on public roads.

Drivers want the visceral feedback loop of a racing game (**Need For Speed / Forza Horizon**) — live rank, rival chase deltas, combo streaks, and boost gauges — **built around smooth, efficient, safe driving**.

## 2. Target Personas
- **The Daily Commuter ("Arjun")**: Drives 20–60 min/day with Android Auto; enjoys beating personal bests and climbing a crew leaderboard without extra effort.
- **The EV / Hybrid Enthusiast**: Already watches kWh/km and regen braking; wants a sleek Taycan/Polestar-grade digital instrument layer with real-time smoothness curves.
- **The Weekend Crew**: Small friend group comparing weekly smoothness rankings and chasing each other's ghost target scores.

## 3. Product Principles & Non-Goals
### Core Principles
- **Safety First**: Scoring *never* rewards raw top speed. Peak scores come from smooth throttle, early coasting/regen braking, and steady pacing.
- **Glanceable HMI**: Car and watch screens optimize for peripheral legibility — large tabular digits, restrained single accent (`#2EE59D`), haptic wrist alerts.
- **Offline-First & Demo-Ready**: Full experience runs offline with seeded rivals and a built-in `TelemetrySimulator` for instant DHU/emulator testing.

### Non-Goals (Explicitly Out of Scope)
- Public-road speed racing or red-light sprint leaderboards.
- Turn-by-turn street navigation replacement (uses `NAVIGATION` category solely for the custom HUD `Surface`).
- Social feeds, comments, or ad-supported gamification clutter.

---

## 4. Core User Journeys
1. **Instant Demo Drive (0 setup)**: Open phone or Android Auto DHU → Demo Mode is ON by default → tap **Start Drive** → watch `PrecisionEcoDial`, live `Smoothness Curve` sparkline, `Eco-Boost` gauge, and `Ghost Chase` strip animate → tap **End Drive** → review XP & new PB on Leaderboard.
2. **Real Commute**: Toggle **GPS** → phone blends `LocationManager` speed + filtered `TYPE_LINEAR_ACCELERATION` → car screen renders live cluster HUD → watch pulses softly on **Boost Ready** or firmly on **Harsh Brake**.
3. **Rival Chase**: Open **Board** → filter `All / Crew / Ghosts` → tap a rival (`ViperZero`, `ApexEcho`, etc.) → lock them as target → live gap delta updates on all 3 surfaces.
4. **Garage Identity**: Open **Driver** → update callsign & vehicle name → instant sync across phone, leaderboard, car, and watch.

---

## 5. Functional Requirements

| ID | Requirement | Priority | Status |
| :--- | :--- | :---: | :---: |
| FR-01 | Real-time Eco + Smoothness scoring engine (smoothness, braking, steadiness, combo `x1.0–x5.0`, Eco-Boost `0–100%`) | P0 | ✅ Shipped |
| FR-02 | Rolling 32-sample smoothness curve history with harsh-event marker indices | P0 | ✅ Shipped |
| FR-03 | Built-in Demo / DHU telemetry simulator | P0 | ✅ Shipped |
| FR-04 | Android Auto custom `Canvas` cluster (`NavigationTemplate` + `SurfaceCallback`) | P0 | ✅ Shipped |
| FR-05 | In-car Leaderboard (`ListTemplate`, single cycling ActionStrip button) & Run Summary (`PaneTemplate`) | P0 | ✅ Shipped |
| FR-06 | Phone Companion App (Live Drive, Leaderboard with podium, Driver Pass & trip history) | P0 | ✅ Shipped |
| FR-07 | Wear OS Companion (`:wear`) with round dial, haptic cues, remote Start/Finish, mini podium, and Tile | P1 | ✅ Shipped |
| FR-08 | Local persistence (`SharedPreferences` JSON) behind async `LeaderboardRepository` | P0 | ✅ Shipped |
| FR-09 | Route sector splits & saved commute checkpoint ghost racing | P1 | Planned |
| FR-10 | Cloud multiplayer sync (Firebase Firestore / Supabase drop-in implementation) | P1 | Planned |
| FR-11 | OBD-II / EV regenerative braking telemetry adapter | P2 | Planned |
| FR-12 | Android Automotive OS (`app-automotive`) native head-unit support | P2 | Planned |

---

## 6. Success Metrics (KPIs)
- **Engagement**: ≥ 4 completed drives per active driver per week.
- **Safety Outcome**: ≥ 15% reduction in harsh-brake events per km over a driver's first 30 days.
- **Reliability**: Crash-free sessions ≥ 99.5%; CI (`Unit Tests`, `Android Lint`, `Build Debug APK`) 100% green on `main`.
- **Performance**: Phone UI 60 fps steady; Car `Surface` ~30 fps; Watch sync latency < 300 ms p95 at ≤ 4 Hz push cap.
