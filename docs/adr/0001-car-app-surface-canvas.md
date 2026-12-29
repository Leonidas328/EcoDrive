# ADR 0001: Use `NavigationTemplate` + `SurfaceCallback` Canvas for Car Screen HUD

- **Status**: Accepted
- **Date**: 2026-12-28

## Context
Android Auto restricts standard apps to template-driven UIs (`ListTemplate`, `GridTemplate`, `PaneTemplate`), which cannot render a live, animated racing/eco telemetry cluster (speed ring, Eco Score, live rank, combo multiplier, and smoothness bars).

## Decision
Declare the `androidx.car.app.category.NAVIGATION` category and `androidx.car.app.ACCESS_SURFACE` permission, then host a custom `SurfaceCallback` 2D `Canvas` renderer (`NfsHudSurfaceRenderer`) inside `NavigationTemplate`.

- Renders at ~30 fps only while the host `Surface` is valid.
- Respects `stableArea` and `visibleArea` insets from the car host.
- Keeps template invalidations limited strictly to button state transitions (`START`/`FINISH`, `DEMO`/`GPS`) so the HUD never flickers.

## Consequences
- **Positive**: Full custom Polestar/Taycan-grade cluster HUD directly on any Android Auto screen and DHU.
- **Trade-off**: Play Store distribution for the `NAVIGATION` category requires Google review; sideloaded/Unknown Sources builds work out of the box.
