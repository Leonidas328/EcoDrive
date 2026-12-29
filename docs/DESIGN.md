# EcoDrive — Design System & HMI Guidelines

EcoDrive adopts a **matte dark automotive precision** language inspired by **Polestar**, **Porsche Track Precision**, **Whoop**, and **Linear** — eliminating visual noise so critical driving telemetry reads in a single peripheral glance.

---

## 1. Color Tokens

| Token | Hex | Role |
| :--- | :---: | :--- |
| `VoidBlack` | `#07080A` | True OLED base canvas (phone, car cluster, Wear OS) |
| `Surface` | `#101217` | Primary card & dock container |
| `SurfaceElevated` | `#171A21` | Subtle active pill / hover lift |
| `Hairline` | `#20252F` | 1 dp structural border & horizontal/vertical dividers |
| `HairlineStrong` | `#2D3442` | Active control outline & dial track |
| `Mint` | `#2EE59D` | Primary signal accent (eco streak, active boost, PB, YOU) |
| `Amber` | `#FFB547` | Chase rival marker & gap delta |
| `Coral` | `#FF5566` | Harsh brake / spike launch alert & End Drive CTA |
| `TextPrimary` | `#F6F7F9` | Primary digits, titles, active icons |
| `TextSecondary` | `#A0A8B8` | Supporting telemetry labels |
| `TextMuted` | `#667085` | Micro-captions, inactive icons, dashed baselines |
| `Gold / Silver / Bronze` | `#E7C777 / #C4CCD6 / #C6936B` | Restrained top-3 podium dots & badges |

> **Rule**: Never stack neon gradients or colored borders on every card. One signal accent per state keeps driver attention effortless.

---

## 2. Typography Scale

All fonts are bundled locally in `app/src/main/res/font/` so rendering is identical offline and across OEMs.

| Role | Family | Weight | Special Settings |
| :--- | :--- | :---: | :--- |
| Display / Wordmark / Titles | **Space Grotesk** | Bold (700) | `-0.5 sp` tracking |
| UI Copy / List Rows / Controls | **Inter** | Regular–SemiBold | Default legibility |
| Live Speed / Score / Rank / Delta | **JetBrains Mono** | Medium–Bold | `fontFeatureSettings = "tnum"` (prevents horizontal jitter) |

---

## 3. Core Component Specifications

### `PrecisionEcoDial`
- **Sweep**: `140°` start angle, `260°` total sweep.
- **Arc stroke**: Thin `6 dp` rounded stroke with single white-core tip indicator.
- **Ticks**: 40 calibrated inner radial ticks (major ticks every 10th step).
- **Center stack**: `KM/H` micro-label → `68 sp` tabular speed → `xN.N` multiplier tag + `BOOST XX%`.

### `LiveTelemetrySparkline`
- Plots last **32** composite eco-quality samples (`0.0–1.0`) using a smooth **cubic Bézier** curve.
- Dashed horizontal reference line at `80%` target quality.
- Vertical gradient area fill (`22% → 0%`) matching current signal state.
- Coral `3 dp` event dots pinned directly to harsh-brake / spike-launch indices.

### `GhostChaseStrip`
- Clean `4 dp` hairline progress bar comparing player score vs. locked rival target.
- Amber vertical tick mark denotes rival threshold; crisp white dot tracks player progress live.

### `MinimalCapsuleDock`
- Floating obsidian pill (`32 dp` radius, `1 dp` `#2D3442` hairline).
- Monochrome outline icons; active tab marked by a `16×3 dp` Signal Mint dash underneath.

---

## 4. Multi-Surface Adaptation

| Surface | Design Adaptation |
| :--- | :--- |
| **Phone (`:app`)** | Full 3-tab cockpit (`Drive`, `Board`, `Driver`) with sparkline & editorial hairline lists |
| **Android Auto** | Matte digital cluster respecting `stableArea`/`visibleArea`, ~30 fps, max 1 titled button in `ListTemplate` ActionStrip |
| **Wear OS (`:wear`)** | Ultra-thin perimeter bezel arc (`5 dp`), zero clutter, distinct tactile haptics (`double-tick` boost, `140 ms` alert harsh brake, `triple-tick` finish) |
