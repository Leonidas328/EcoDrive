package com.ecodrive.wear.data

import org.json.JSONObject

data class WatchPodiumEntry(
    val rank: Int,
    val callsign: String,
    val score: Int,
    val isPlayer: Boolean
)

data class WatchHudState(
    val connected: Boolean = false,
    val status: String = "IDLE",
    val score: Int = 100,
    val grade: String = "S",
    val harshBrakeCount: Int = 0,
    val speedKmh: Float = 0f,
    val ecoBoostPct: Float = 100f,
    val comboMultiplier: Float = 1.0f,
    val currentRank: Int = 8,
    val totalDrivers: Int = 8,
    val nextRivalCallsign: String = "QuietTurbo",
    val gapToNextRival: Int = 2450,
    val feedback: String = "NONE",
    val feedbackLabel: String = "",
    val isDemoMode: Boolean = true,
    val callsign: String = "PLAYER_1",
    val updatedAtMs: Long = 0L,
    val podium: List<WatchPodiumEntry> = defaultPodium
) {
    val isActive: Boolean get() = status == "ACTIVE"

    companion object {
        val defaultPodium = listOf(
            WatchPodiumEntry(1, "ViperZero", 9840, false),
            WatchPodiumEntry(2, "ApexEcho", 8620, false),
            WatchPodiumEntry(3, "NeonLeaf", 7450, false)
        )

        fun fromJson(raw: String, connected: Boolean = true): WatchHudState? {
            return runCatching {
                val obj = JSONObject(raw)
                val podiumArr = obj.optJSONArray("podium")
                val podium = if (podiumArr != null && podiumArr.length() > 0) {
                    List(podiumArr.length()) { i ->
                        val p = podiumArr.getJSONObject(i)
                        WatchPodiumEntry(
                            rank = p.optInt("rank", i + 1),
                            callsign = p.optString("callsign", "RIVAL"),
                            score = p.optInt("score", 0),
                            isPlayer = p.optBoolean("isPlayer", false)
                        )
                    }
                } else {
                    defaultPodium
                }
                WatchHudState(
                    connected = connected,
                    status = obj.optString("status", "IDLE"),
                    score = obj.optInt("score", 100).coerceIn(0, 100),
                    grade = obj.optString("grade", "S"),
                    harshBrakeCount = obj.optInt("harshBrakeCount", 0),
                    speedKmh = obj.optDouble("speedKmh", 0.0).toFloat(),
                    ecoBoostPct = obj.optDouble("ecoBoostPct", 0.0).toFloat(),
                    comboMultiplier = obj.optDouble("comboMultiplier", 1.0).toFloat(),
                    currentRank = obj.optInt("currentRank", 8),
                    totalDrivers = obj.optInt("totalDrivers", 8),
                    nextRivalCallsign = obj.optString("nextRivalCallsign", "RIVAL"),
                    gapToNextRival = obj.optInt("gapToNextRival", 0),
                    feedback = obj.optString("feedback", "NONE"),
                    feedbackLabel = obj.optString("feedbackLabel", ""),
                    isDemoMode = obj.optBoolean("isDemoMode", true),
                    callsign = obj.optString("callsign", "PLAYER_1"),
                    updatedAtMs = obj.optLong("updatedAtMs", 0L),
                    podium = podium
                )
            }.getOrNull()
        }
    }
}
