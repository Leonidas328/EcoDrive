# EcoDrive — Scoring Engine Technical Specification

Implementation: [EcoScoringEngine.kt](file:///D:/Work/EcoDrive/app/src/main/java/com/ecodrive/app/scoring/EcoScoringEngine.kt)

---

## 1. Input Signal
Each telemetry tick emits a `TelemetrySample`:
- `timestampMs: Long`
- `speedKmh: Float`
- `longitudinalAccelMs2: Float` (`+` acceleration, `−` braking)
- `lateralAccelMs2: Float` (cornering g-force)
- `distanceDeltaKm: Float`

In **GPS Mode**, `RunController` applies a low-pass filter (`0.7 * prev + 0.3 * raw`) to `TYPE_LINEAR_ACCELERATION` to eliminate phone-mount vibration noise, then blends `0.65 * gpsAccel + 0.35 * sensorAccel`.

---

## 2. Per-Sample Component Quality (`0..100`)

| Component | Weight | Thresholds |
| :--- | :---: | :--- |
| **Smoothness** (launch 70% + lateral 30%) | **40%** | `> 2.8 m/s²` harsh (25), `> 1.6 m/s²` moderate (65), else 100 |
| **Braking** | **35%** | `< -3.2 m/s²` harsh (20), `< -1.8 m/s²` moderate (68), `-1.8..-0.5` clean regen (100), else 98 |
| **Steady Pacing** | **25%** | `< 5 km/h` idle (85), `Δv ≤ 4 km/h & v ≤ 100 km/h` (100), `Δv ≤ 8 & v ≤ 115` (78), else 45 |

---

## 3. Combo Multiplier & Eco-Boost Dynamics

| Event | Eco-Boost Δ | Combo Multiplier Δ | Feedback Event |
| :--- | :---: | :---: | :--- |
| Harsh Brake (`< -3.2 m/s²`) | `-24%` | `-1.2` (floor `1.0`) | `HARSH_BRAKE` |
| Spike Launch (`> 2.8 m/s²`) | `-16%` | `-0.8` (floor `1.0`) | `HARD_LAUNCH` |
| Clean Regen Brake (`-1.8..-0.7 m/s²`) | `+6.5% / s` | `+0.08 / s` | `GENTLE_BRAKE` |
| Smooth Cruise (`v ≥ 10 km/h`) | `+4.5% / s` | `+0.055 / s` | `GREEN_WAVE` / `BOOST_READY` |

- **Boost cap**: `0..100%`
- **Combo cap**: `x1.0..x5.0`
- **Moving bonus**: `1.0` when `speedKmh ≥ 8`, `0.2` when stopped (prevents idle farming)
- **Boost bonus**: `1.25×` when `ecoBoostPct ≥ 80%`

```
pointsDelta = compositeQuality × movingBonus × boostBonus × comboMultiplier × dtSec × 42.0
```

---

## 4. Sparkline Rolling Buffer
- Maintains a capped `ArrayDeque` of the last **32** `compositeQuality` values (`0.0–1.0`).
- Tracks parallel boolean flags so `harshEventIndices` highlights exact braking/launch spikes on `LiveTelemetrySparkline`.

---

## 5. Post-Run XP Formula
```
xpEarned = (score / 12) + (smoothnessPct × 2) + (if finalRank ≤ 3 then 150 else 50)
```
