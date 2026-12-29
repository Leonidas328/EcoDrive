package com.ecodrive.app.scoring

import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.LeaderboardEntry
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TelemetrySample
import com.ecodrive.app.model.TripRecord
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin Eco + Smoothness scoring engine.
 * Rewards steady throttle, gentle braking, smooth cornering, and streak combos.
 * Intentionally never rewards raw top speed.
 */
class EcoScoringEngine {

    private var lastSample: TelemetrySample? = null
    private var startTimeMs: Long = 0L
    private var smoothScoreAccum: Double = 0.0
    private var brakeScoreAccum: Double = 0.0
    private var steadyScoreAccum: Double = 0.0
    private var sampleCount: Int = 0

    private var rawPoints: Double = 0.0
    private var distanceKm: Float = 0f
    private var comboMultiplier: Float = 1.0f
    private var maxCombo: Float = 1.0f
    private var ecoBoostPct: Float = 25f
    private var smoothStreakSec: Float = 0f
    private var feedback: FeedbackEvent = FeedbackEvent.NONE
    private var feedbackTtlSec: Float = 0f

    private var lastSpeedKmh: Float = 0f
    private val qualityHistory = ArrayDeque<Float>()
    private val harshHistory = ArrayDeque<Boolean>()

    fun start(nowMs: Long, isDemoMode: Boolean, rivals: List<LeaderboardEntry>, targetRivalId: String): LiveRunState {
        lastSample = null
        startTimeMs = nowMs
        smoothScoreAccum = 0.0
        brakeScoreAccum = 0.0
        steadyScoreAccum = 0.0
        sampleCount = 0
        rawPoints = 0.0
        distanceKm = 0f
        comboMultiplier = 1.0f
        maxCombo = 1.0f
        ecoBoostPct = 25f
        smoothStreakSec = 0f
        feedback = FeedbackEvent.NONE
        feedbackTtlSec = 0f
        lastSpeedKmh = 0f
        qualityHistory.clear()
        harshHistory.clear()
        return buildState(RunStatus.ACTIVE, nowMs, isDemoMode, rivals, targetRivalId)
    }

    fun onSample(
        sample: TelemetrySample,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>,
        targetRivalId: String
    ): LiveRunState {
        val prev = lastSample
        lastSample = sample
        val dtSec = if (prev == null) 0.5f else ((sample.timestampMs - prev.timestampMs) / 1000f).coerceIn(0.05f, 5f)
        if (feedbackTtlSec > 0f) {
            feedbackTtlSec -= dtSec
            if (feedbackTtlSec <= 0f) feedback = FeedbackEvent.NONE
        }

        val absAccel = abs(sample.longitudinalAccelMs2)
        val absLat = abs(sample.lateralAccelMs2)
        val speedDelta = abs(sample.speedKmh - lastSpeedKmh)
        lastSpeedKmh = sample.speedKmh

        // Compute normalized component scores (0..100) for this sample
        val launchQuality = when {
            sample.longitudinalAccelMs2 > HARSH_ACCEL_MS2 -> 25.0
            sample.longitudinalAccelMs2 > MODERATE_ACCEL_MS2 -> 65.0
            else -> 100.0
        }
        val lateralQuality = when {
            absLat > 4.0f -> 35.0
            absLat > 2.4f -> 72.0
            else -> 100.0
        }
        val smoothQuality = (launchQuality * 0.7) + (lateralQuality * 0.3)

        val brakeQuality = when {
            sample.longitudinalAccelMs2 < -HARSH_BRAKE_MS2 -> 20.0
            sample.longitudinalAccelMs2 < -MODERATE_BRAKE_MS2 -> 68.0
            sample.longitudinalAccelMs2 < -0.5f -> 100.0 // clean regen / coasting brake
            else -> 98.0
        }

        // Steady driving in realistic commute band (20..95 km/h) scores highest; never rewards speeding
        val steadyQuality = when {
            sample.speedKmh < 5f -> 85.0 // idling / red light
            speedDelta <= 4.0f && sample.speedKmh <= 100f -> 100.0
            speedDelta <= 8.0f && sample.speedKmh <= 115f -> 78.0
            else -> 45.0
        }

        sampleCount++
        smoothScoreAccum += smoothQuality
        brakeScoreAccum += brakeQuality
        steadyScoreAccum += steadyQuality
        distanceKm += max(0f, sample.distanceDeltaKm)

        val isHarshBrake = sample.longitudinalAccelMs2 < -HARSH_BRAKE_MS2
        val isHardLaunch = sample.longitudinalAccelMs2 > HARSH_ACCEL_MS2
        val isMovingSmoothly = !isHarshBrake && !isHardLaunch && sample.speedKmh >= 10f

        when {
            isHarshBrake -> {
                comboMultiplier = max(1.0f, comboMultiplier - 1.2f)
                ecoBoostPct = max(0f, ecoBoostPct - 24f)
                smoothStreakSec = 0f
                setFeedback(FeedbackEvent.HARSH_BRAKE, 2.2f)
            }
            isHardLaunch -> {
                comboMultiplier = max(1.0f, comboMultiplier - 0.8f)
                ecoBoostPct = max(0f, ecoBoostPct - 16f)
                smoothStreakSec = 0f
                setFeedback(FeedbackEvent.HARD_LAUNCH, 2.0f)
            }
            sample.longitudinalAccelMs2 in -MODERATE_BRAKE_MS2..-0.7f && sample.speedKmh > 12f -> {
                smoothStreakSec += dtSec
                ecoBoostPct = min(100f, ecoBoostPct + dtSec * 6.5f)
                comboMultiplier = min(5.0f, comboMultiplier + dtSec * 0.08f)
                if (feedback == FeedbackEvent.NONE) setFeedback(FeedbackEvent.GENTLE_BRAKE, 1.5f)
            }
            isMovingSmoothly -> {
                smoothStreakSec += dtSec
                ecoBoostPct = min(100f, ecoBoostPct + dtSec * 4.5f)
                comboMultiplier = min(5.0f, comboMultiplier + dtSec * 0.055f)
                if (ecoBoostPct >= 95f && feedback != FeedbackEvent.BOOST_READY) {
                    setFeedback(FeedbackEvent.BOOST_READY, 2.0f)
                } else if (smoothStreakSec > 10f && feedback == FeedbackEvent.NONE) {
                    setFeedback(FeedbackEvent.GREEN_WAVE, 1.8f)
                }
            }
        }
        if (comboMultiplier > maxCombo) maxCombo = comboMultiplier

        // Tick points: eco quality * speed factor (capped at safe cruise) * combo multiplier
        val compositeQuality = (smoothQuality * 0.4 + brakeQuality * 0.35 + steadyQuality * 0.25) / 100.0
        qualityHistory.addLast(compositeQuality.toFloat().coerceIn(0f, 1f))
        harshHistory.addLast(isHarshBrake || isHardLaunch)
        if (qualityHistory.size > MAX_HISTORY_SAMPLES) {
            qualityHistory.removeFirst()
            harshHistory.removeFirst()
        }
        val movingBonus = if (sample.speedKmh >= 8f) 1.0 else 0.2
        val boostBonus = if (ecoBoostPct >= 80f) 1.25 else 1.0
        val pointsDelta = compositeQuality * movingBonus * boostBonus * comboMultiplier * dtSec * BASE_PTS_PER_SEC
        rawPoints += max(0.0, pointsDelta)

        return buildState(RunStatus.ACTIVE, sample.timestampMs, isDemoMode, rivals, targetRivalId)
    }

    fun finish(
        nowMs: Long,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>,
        targetRivalId: String,
        previousBestScore: Int
    ): Pair<LiveRunState, TripRecord> {
        val state = buildState(RunStatus.FINISHED, nowMs, isDemoMode, rivals, targetRivalId)
        val xpEarned = (state.score / 12) + (state.smoothnessPct * 2) + if (state.currentRank <= 3) 150 else 50
        val isPb = state.score > previousBestScore
        val record = TripRecord(
            id = UUID.randomUUID().toString(),
            timestampMs = nowMs,
            score = state.score,
            distanceKm = state.distanceKm,
            durationSec = state.durationSec,
            maxCombo = state.maxCombo,
            smoothnessPct = state.smoothnessPct,
            brakingPct = state.brakingPct,
            consistencyPct = state.consistencyPct,
            finalRank = state.currentRank,
            xpEarned = xpEarned,
            isPersonalBest = isPb,
            isDemo = isDemoMode
        )
        return state.copy(lastTrip = record) to record
    }

    private fun setFeedback(event: FeedbackEvent, ttlSec: Float) {
        feedback = event
        feedbackTtlSec = ttlSec
    }

    private fun buildState(
        status: RunStatus,
        nowMs: Long,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>,
        targetRivalId: String
    ): LiveRunState {
        val score = rawPoints.roundToInt()
        val smoothness = if (sampleCount == 0) 100 else (smoothScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)
        val braking = if (sampleCount == 0) 100 else (brakeScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)
        val consistency = if (sampleCount == 0) 100 else (steadyScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)
        val durationSec = ((nowMs - startTimeMs) / 1000L).toInt().coerceAtLeast(0)

        val sortedRivals = rivals.filterNot { it.isPlayer }.sortedByDescending { it.bestScore }
        val rank = sortedRivals.count { it.bestScore > score } + 1
        val total = sortedRivals.size + 1

        val aheadRival = sortedRivals.lastOrNull { it.bestScore > score }
        val nextCallsign = aheadRival?.callsign ?: "P1 LEADER"
        val gap = if (aheadRival != null) aheadRival.bestScore - score else 0

        val target = sortedRivals.firstOrNull { it.id == targetRivalId } ?: sortedRivals.firstOrNull()

        return LiveRunState(
            status = status,
            score = score,
            speedKmh = lastSpeedKmh,
            distanceKm = distanceKm,
            durationSec = durationSec,
            ecoBoostPct = ecoBoostPct,
            comboMultiplier = (comboMultiplier * 10f).roundToInt() / 10f,
            maxCombo = (maxCombo * 10f).roundToInt() / 10f,
            streakSeconds = smoothStreakSec.roundToInt(),
            smoothnessPct = smoothness,
            brakingPct = braking,
            consistencyPct = consistency,
            currentRank = rank,
            totalDrivers = total,
            nextRivalCallsign = nextCallsign,
            gapToNextRival = gap,
            targetRivalCallsign = target?.callsign ?: "ViperZero",
            targetRivalScore = target?.bestScore ?: 9840,
            feedback = feedback,
            isDemoMode = isDemoMode,
            recentQualityHistory = qualityHistory.toList(),
            harshEventIndices = harshHistory.mapIndexedNotNull { idx, harsh -> if (harsh) idx else null }
        )
    }

    companion object {
        const val HARSH_ACCEL_MS2 = 2.8f
        const val MODERATE_ACCEL_MS2 = 1.6f
        const val HARSH_BRAKE_MS2 = 3.2f
        const val MODERATE_BRAKE_MS2 = 1.8f
        const val MAX_HISTORY_SAMPLES = 32
        private const val BASE_PTS_PER_SEC = 42.0
    }
}
