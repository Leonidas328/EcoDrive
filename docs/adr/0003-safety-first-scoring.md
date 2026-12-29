# ADR 0003: Safety-First Eco & Smoothness Scoring

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
Gamifying driving on public roads carries a serious safety hazard if the app rewards raw top speed, aggressive launches, or shortened lap times.

## Decision
`EcoScoringEngine` intentionally awards points strictly for:
- **Smoothness (40%)** — low longitudinal & lateral acceleration variance
- **Braking (35%)** — early coasting / regenerative braking
- **Steady Pacing (25%)** — minimal speed oscillation within safe commute bands (penalizes speeds above 100–115 km/h)

Harsh braking (`< -3.2 m/s²`) and spike launches (`> 2.8 m/s²`) immediately drain Eco-Boost, drop the combo multiplier, trigger a subtle wrist haptic alert on Wear OS, and plot a coral marker on the smoothness sparkline.

## Consequences
- **Positive**: Safe, legally compliant, genuinely improves fuel/EV range while preserving the visceral feedback loop of a racing game.
- **Trade-off**: Future route sector splits must compare *efficiency/smoothness scores* per segment rather than raw elapsed time.
