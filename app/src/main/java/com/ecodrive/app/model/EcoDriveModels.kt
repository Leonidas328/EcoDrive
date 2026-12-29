package com.ecodrive.app.model

enum class LeaderboardFilter(val label: String) {
    ALL("ALL"),
    FRIENDS("CREW"),
    GHOSTS("GHOSTS")
}

enum class RunStatus {
    IDLE,
    ACTIVE,
    FINISHED
}

enum class FeedbackEvent(val label: String) {
    NONE(""),
    GREEN_WAVE("SMOOTH STREAK"),
    GENTLE_BRAKE("CLEAN BRAKE"),
    BOOST_READY("ECO BOOST"),
    HARSH_BRAKE("HARSH BRAKE"),
    HARD_LAUNCH("SPIKE LAUNCH")
}

data class TelemetrySample(
    val timestampMs: Long,
    val speedKmh: Float,
    val longitudinalAccelMs2: Float, // + accelerating, - braking
    val lateralAccelMs2: Float = 0f,
    val distanceDeltaKm: Float = 0f
)

data class DriverProfile(
    val callsign: String = "PLAYER_1",
    val carName: String = "Daily Commuter",
    val totalXp: Long = 1200L,
    val totalRuns: Int = 0,
    val bestScore: Int = 0,
    val demoMode: Boolean = true,
    val targetRivalId: String = "rival_viper"
)

data class LeaderboardEntry(
    val id: String,
    val callsign: String,
    val carName: String,
    val bestScore: Int,
    val smoothnessPct: Int,
    val brakingPct: Int,
    val consistencyPct: Int,
    val isFriend: Boolean = false,
    val isGhost: Boolean = false,
    val isPlayer: Boolean = false,
    val rank: Int = 1
)

data class TripRecord(
    val id: String,
    val timestampMs: Long,
    val score: Int,
    val distanceKm: Float,
    val durationSec: Int,
    val maxCombo: Float,
    val smoothnessPct: Int,
    val brakingPct: Int,
    val consistencyPct: Int,
    val finalRank: Int,
    val xpEarned: Int,
    val isPersonalBest: Boolean,
    val isDemo: Boolean
)

data class LiveRunState(
    val status: RunStatus = RunStatus.IDLE,
    val score: Int = 0,
    val speedKmh: Float = 0f,
    val distanceKm: Float = 0f,
    val durationSec: Int = 0,
    val ecoBoostPct: Float = 25f,          // 0..100
    val comboMultiplier: Float = 1.0f,     // 1.0..5.0
    val maxCombo: Float = 1.0f,
    val streakSeconds: Int = 0,
    val smoothnessPct: Int = 100,
    val brakingPct: Int = 100,
    val consistencyPct: Int = 100,
    val currentRank: Int = 8,
    val totalDrivers: Int = 8,
    val nextRivalCallsign: String = "QuietTurbo",
    val gapToNextRival: Int = 0,
    val targetRivalCallsign: String = "ViperZero",
    val targetRivalScore: Int = 9840,
    val feedback: FeedbackEvent = FeedbackEvent.NONE,
    val isDemoMode: Boolean = true,
    val lastTrip: TripRecord? = null,
    val recentQualityHistory: List<Float> = emptyList(),
    val harshEventIndices: List<Int> = emptyList(),
    val currentSector: Int = 1,
    val totalSectors: Int = 4,
    val sectorDeltaPts: Int = 0,
    val lastSectorLabel: String = "",
    val obdRegenKw: Float? = null,
    val obdBatterySocPct: Float? = null
)
