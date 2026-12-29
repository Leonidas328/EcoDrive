package com.ecodrive.app.telemetry

import kotlin.math.sin

data class VehicleObdSnapshot(
    val timestampMs: Long,
    val speedKmh: Float? = null,
    val rpm: Int? = null,
    val throttlePct: Float? = null,
    val batterySocPct: Float? = null,
    val regenPowerKw: Float? = null // positive = charging/regen, negative = discharging
)

interface VehicleTelemetryAdapter {
    val name: String
    val isConnected: Boolean
    fun pollSnapshot(nowMs: Long): VehicleObdSnapshot?
}

/**
 * Pure Kotlin parser for standard ELM327 OBD-II hex response frames.
 * Supported Mode 01 PIDs:
 * - 010D: Vehicle speed (km/h)
 * - 010C: Engine RPM
 * - 0111: Throttle position (%)
 * - 015B: Hybrid / EV battery pack remaining life / SOC (%)
 */
object Elm327Parser {

    fun parseSpeedKmh(rawFrame: String): Float? {
        val bytes = extractPayloadBytes(rawFrame, expectedHeader = listOf("41", "0D")) ?: return null
        return bytes.firstOrNull()?.toFloat()
    }

    fun parseRpm(rawFrame: String): Int? {
        val bytes = extractPayloadBytes(rawFrame, expectedHeader = listOf("41", "0C")) ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    fun parseThrottlePct(rawFrame: String): Float? {
        val bytes = extractPayloadBytes(rawFrame, expectedHeader = listOf("41", "11")) ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100f) / 255f
    }

    fun parseBatterySocPct(rawFrame: String): Float? {
        val bytes = extractPayloadBytes(rawFrame, expectedHeader = listOf("41", "5B")) ?: return null
        val a = bytes.firstOrNull() ?: return null
        return (a * 100f) / 255f
    }

    private fun extractPayloadBytes(rawFrame: String, expectedHeader: List<String>): List<Int>? {
        val tokens = rawFrame
            .trim()
            .replace(">", "")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .map { it.uppercase() }

        val idx = tokens.windowed(expectedHeader.size).indexOfFirst { it == expectedHeader }
        if (idx < 0) return null
        return tokens
            .drop(idx + expectedHeader.size)
            .mapNotNull { it.toIntOrNull(16) }
    }
}

/**
 * Built-in EV/Hybrid OBD-II simulator for testing regen braking telemetry without hardware.
 */
class SimulatedObdAdapter : VehicleTelemetryAdapter {
    override val name: String = "Simulated EV OBD-II"
    override val isConnected: Boolean = true
    private var tick = 0

    override fun pollSnapshot(nowMs: Long): VehicleObdSnapshot {
        tick++
        val wave = sin(tick * 0.2).toFloat()
        val regenKw = if (wave < -0.25f) (-wave * 48f) else (-wave * 32f)
        val soc = (78f - (tick * 0.01f)).coerceIn(20f, 100f)
        return VehicleObdSnapshot(
            timestampMs = nowMs,
            speedKmh = (48f + wave * 18f).coerceIn(10f, 95f),
            rpm = 0, // EV direct drive
            throttlePct = ((wave + 1f) * 35f).coerceIn(0f, 100f),
            batterySocPct = soc,
            regenPowerKw = regenKw
        )
    }
}
