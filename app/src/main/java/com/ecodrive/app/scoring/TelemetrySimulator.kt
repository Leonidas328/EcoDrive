package com.ecodrive.app.scoring

import com.ecodrive.app.model.TelemetrySample
import kotlin.math.sin

/**
 * Generates realistic commute telemetry for Android Auto DHU and phone Demo Mode.
 * Alternates between smooth cruising, gentle regen braking, and occasional traffic events.
 */
class TelemetrySimulator {
    private var tick: Int = 0
    private var currentSpeedKmh: Float = 24f

    fun reset() {
        tick = 0
        currentSpeedKmh = 24f
    }

    fun nextSample(nowMs: Long, dtSec: Float = 0.5f): TelemetrySample {
        tick++
        val phase = tick % 64

        val accelMs2 = when {
            phase in 0..8 -> 1.15f + (sin(tick * 0.4).toFloat() * 0.25f)      // gentle launch
            phase in 9..34 -> sin(tick * 0.25).toFloat() * 0.45f               // smooth cruise (builds eco boost!)
            phase in 35..43 -> -1.25f                                          // clean regenerative braking
            phase == 44 -> -3.6f                                               // occasional sudden brake event
            phase in 45..52 -> 0.8f                                            // recovery
            phase in 53..60 -> 0.2f                                            // green wave glide
            else -> -0.6f
        }

        val speedDeltaKmh = accelMs2 * dtSec * 3.6f
        currentSpeedKmh = (currentSpeedKmh + speedDeltaKmh).coerceIn(12f, 88f)

        val latAccel = (sin(tick * 0.18).toFloat() * 0.9f)
        val distanceKm = (currentSpeedKmh / 3600f) * dtSec

        return TelemetrySample(
            timestampMs = nowMs,
            speedKmh = currentSpeedKmh,
            longitudinalAccelMs2 = accelMs2,
            lateralAccelMs2 = latAccel,
            distanceDeltaKm = distanceKm
        )
    }
}
