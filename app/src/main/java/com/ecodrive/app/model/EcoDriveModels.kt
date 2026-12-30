package com.ecodrive.app.model

enum class LeaderboardFilter(val label: String) {
    ALL("ALL"),
    FRIENDS("CREW"),
    GHOSTS("BEST")
}

enum class RunStatus {
    IDLE,
    ACTIVE,
    FINISHED
}

enum class TripType(val label: String) {
    COMMUTE("Commute"),
    CITY("City"),
    HIGHWAY("Highway")
}

enum class DriveGrade(val letter: String, val caption: String) {
    S("S", "Smooth Pro"),
    A("A", "Great Drive"),
    B("B", "Solid"),
    C("C", "Rough"),
    D("D", "Needs Work");

    companion object {
        fun fromScore(score: Int): DriveGrade = when {
            score >= 90 -> S
            score >= 78 -> A
            score >= 64 -> B
            score >= 50 -> C
            else -> D
        }
    }
}

enum class FeedbackEvent(val label: String) {
    NONE("Ready to drive"),
    GREEN_WAVE("Steady cruise — keeping your grade up"),
    GENTLE_BRAKE("Smooth braking — clean stop"),
    BOOST_READY("Pro smoothness streak"),
    HARSH_BRAKE("Hard brake detected — ease in earlier"),
    HARD_LAUNCH("Aggressive launch — smoother throttle helps")
}

data class TelemetrySample(
    val timestampMs: Long,
    val speedKmh: Float,
    val longitudinalAccelMs2: Float, // + accelerating, - braking
    val lateralAccelMs2: Float = 0f,
    val distanceDeltaKm: Float = 0f
)

data class DriverProfile(
    val callsign: String = "Driver",
    val carName: String = "Tata Nexon",
    val totalXp: Long = 0L,
    val totalRuns: Int = 0,
    val bestScore: Int = 0,
    val demoMode: Boolean = true,
    val targetRivalId: String = "",
    val hasSeenIntro: Boolean = false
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
    val score: Int,                  // 0..100 Eco Drive Score
    val grade: String = DriveGrade.fromScore(score).letter,
    val tripType: String = TripType.COMMUTE.label,
    val distanceKm: Float,
    val durationSec: Int,
    val harshBrakeCount: Int = 0,
    val hardLaunchCount: Int = 0,
    val cleanStopCount: Int = 0,
    val smoothnessPct: Int,
    val brakingPct: Int,
    val consistencyPct: Int,
    val finalRank: Int,
    val xpEarned: Int,
    val coachingTip: String = "",
    val isPersonalBest: Boolean,
    val isDemo: Boolean,
    val maxCombo: Float = 1.0f
)

data class LiveRunState(
    val status: RunStatus = RunStatus.IDLE,
    val score: Int = 100,                      // Intuitive 0..100 Eco Drive Score
    val grade: DriveGrade = DriveGrade.S,
    val tripType: TripType = TripType.COMMUTE,
    val speedKmh: Float = 0f,
    val distanceKm: Float = 0f,
    val durationSec: Int = 0,
    val ecoBoostPct: Float = 100f,             // Mirrors smoothness 0..100 for gauge compatibility
    val comboMultiplier: Float = 1.0f,
    val maxCombo: Float = 1.0f,
    val streakSeconds: Int = 0,
    val harshBrakeCount: Int = 0,
    val hardLaunchCount: Int = 0,
    val cleanStopCount: Int = 0,
    val smoothnessPct: Int = 100,
    val brakingPct: Int = 100,
    val consistencyPct: Int = 100,
    val currentRank: Int = 1,
    val totalDrivers: Int = 1,
    val nextRivalCallsign: String = "",
    val gapToNextRival: Int = 0,
    val targetRivalCallsign: String = "",
    val targetRivalScore: Int = 0,
    val feedback: FeedbackEvent = FeedbackEvent.NONE,
    val eventMessage: String = "Tap Start Drive to begin tracking",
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
