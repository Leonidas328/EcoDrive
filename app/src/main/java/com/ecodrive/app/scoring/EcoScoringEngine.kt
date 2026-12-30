package com.ecodrive.app.scoring

import com.ecodrive.app.model.DriveGrade
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.LeaderboardEntry
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TelemetrySample
import com.ecodrive.app.model.TripRecord
import com.ecodrive.app.model.TripType
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Intuitive 0–100 Eco Drive scoring engine.
 * Every driver starts at 100 (Grade S). Harsh braking, spike launches, and erratic pacing
 * lower the score in real time with a plain-English reason explaining why.
 * Clean cruising and gentle stops build your clean streak and recover your score.
 */
class EcoScoringEngine {

    private var lastSample: TelemetrySample? = null
    private var startTimeMs: Long = 0L
    private var smoothScoreAccum: Double = 0.0
    private var brakeScoreAccum: Double = 0.0
    private var steadyScoreAccum: Double = 0.0
    private var sampleCount: Int = 0

    private var distanceKm: Float = 0f
    private var smoothStreakSec: Float = 0f
    private var harshBrakeCount: Int = 0
    private var hardLaunchCount: Int = 0
    private var cleanStopCount: Int = 0
    private var wasGentleBraking: Boolean = false
    private var activeTripType: TripType = TripType.COMMUTE

    private var feedback: FeedbackEvent = FeedbackEvent.NONE
    private var eventMessage: String = "Tap Start Drive to begin tracking"
    private var feedbackTtlSec: Float = 0f
    private var lastSpeedKmh: Float = 0f

    private val qualityHistory = ArrayDeque<Float>()
    private val harshHistory = ArrayDeque<Boolean>()

    fun start(
        nowMs: Long,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>,
        targetRivalId: String,
        tripType: TripType = TripType.COMMUTE
    ): LiveRunState {
        lastSample = null
        startTimeMs = nowMs
        smoothScoreAccum = 0.0
        brakeScoreAccum = 0.0
        steadyScoreAccum = 0.0
        sampleCount = 0
        distanceKm = 0f
        smoothStreakSec = 0f
        harshBrakeCount = 0
        hardLaunchCount = 0
        cleanStopCount = 0
        wasGentleBraking = false
        activeTripType = tripType
        feedback = FeedbackEvent.NONE
        eventMessage = if (isDemoMode) {
            "Simulated drive started — watch how events affect your score"
        } else {
            "Tracking with GPS + motion sensors"
        }
        feedbackTtlSec = 3.0f
        lastSpeedKmh = 0f
        qualityHistory.clear()
        harshHistory.clear()
        return buildState(RunStatus.ACTIVE, nowMs, isDemoMode, rivals)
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
            if (feedbackTtlSec <= 0f) {
                feedback = FeedbackEvent.NONE
                eventMessage = if (smoothStreakSec >= 8f) {
                    "Clean streak: ${smoothStreakSec.roundToInt()}s of smooth driving"
                } else {
                    "Steady pacing — keep throttle and brakes gentle"
                }
            }
        }

        val absLat = abs(sample.lateralAccelMs2)
        val speedDelta = abs(sample.speedKmh - lastSpeedKmh)
        lastSpeedKmh = sample.speedKmh

        val launchQuality = when {
            sample.longitudinalAccelMs2 > HARSH_ACCEL_MS2 -> 30.0
            sample.longitudinalAccelMs2 > MODERATE_ACCEL_MS2 -> 72.0
            else -> 100.0
        }
        val lateralQuality = when {
            absLat > 4.0f -> 40.0
            absLat > 2.4f -> 75.0
            else -> 100.0
        }
        val smoothQuality = (launchQuality * 0.7) + (lateralQuality * 0.3)

        val brakeQuality = when {
            sample.longitudinalAccelMs2 < -HARSH_BRAKE_MS2 -> 20.0
            sample.longitudinalAccelMs2 < -MODERATE_BRAKE_MS2 -> 70.0
            sample.longitudinalAccelMs2 < -0.5f -> 100.0
            else -> 98.0
        }

        val steadyQuality = when {
            sample.speedKmh < 5f -> 90.0
            speedDelta <= 4.0f && sample.speedKmh <= 100f -> 100.0
            speedDelta <= 8.0f && sample.speedKmh <= 115f -> 78.0
            else -> 50.0
        }

        sampleCount++
        smoothScoreAccum += smoothQuality
        brakeScoreAccum += brakeQuality
        steadyScoreAccum += steadyQuality
        distanceKm += max(0f, sample.distanceDeltaKm)

        val isHarshBrake = sample.longitudinalAccelMs2 < -HARSH_BRAKE_MS2
        val isHardLaunch = sample.longitudinalAccelMs2 > HARSH_ACCEL_MS2
        val isGentleBrake = sample.longitudinalAccelMs2 in -MODERATE_BRAKE_MS2..-0.7f && sample.speedKmh > 12f
        val isMovingSmoothly = !isHarshBrake && !isHardLaunch && sample.speedKmh >= 10f

        when {
            isHarshBrake -> {
                harshBrakeCount++
                smoothStreakSec = 0f
                wasGentleBraking = false
                setFeedback(
                    FeedbackEvent.HARSH_BRAKE,
                    "Hard brake at ${sample.speedKmh.roundToInt()} km/h — ease off earlier",
                    2.8f
                )
            }
            isHardLaunch -> {
                hardLaunchCount++
                smoothStreakSec = 0f
                wasGentleBraking = false
                setFeedback(
                    FeedbackEvent.HARD_LAUNCH,
                    "Quick launch — gentler throttle saves fuel",
                    2.4f
                )
            }
            isGentleBrake -> {
                smoothStreakSec += dtSec
                if (!wasGentleBraking) {
                    cleanStopCount++
                    wasGentleBraking = true
                }
                if (feedback == FeedbackEvent.NONE) {
                    setFeedback(FeedbackEvent.GENTLE_BRAKE, "Smooth braking — nice anticipation", 1.8f)
                }
            }
            isMovingSmoothly -> {
                wasGentleBraking = false
                smoothStreakSec += dtSec
                if (smoothStreakSec >= 15f && feedback == FeedbackEvent.NONE) {
                    setFeedback(
                        FeedbackEvent.BOOST_READY,
                        "Pro streak — ${smoothStreakSec.roundToInt()}s with zero harsh events",
                        2.0f
                    )
                } else if (smoothStreakSec >= 8f && feedback == FeedbackEvent.NONE) {
                    setFeedback(FeedbackEvent.GREEN_WAVE, "Steady cruise — maintaining your grade", 1.8f)
                }
            }
        }

        val compositeQuality = (smoothQuality * 0.4 + brakeQuality * 0.35 + steadyQuality * 0.25) / 100.0
        qualityHistory.addLast(compositeQuality.toFloat().coerceIn(0f, 1f))
        harshHistory.addLast(isHarshBrake || isHardLaunch)
        if (qualityHistory.size > MAX_HISTORY_SAMPLES) {
            qualityHistory.removeFirst()
            harshHistory.removeFirst()
        }

        return buildState(RunStatus.ACTIVE, sample.timestampMs, isDemoMode, rivals)
    }

    fun finish(
        nowMs: Long,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>,
        targetRivalId: String,
        previousBestScore: Int
    ): Pair<LiveRunState, TripRecord> {
        val state = buildState(RunStatus.FINISHED, nowMs, isDemoMode, rivals)
        val tip = buildCoachingTip(state)
        val xpEarned = state.score + if (state.grade == DriveGrade.S) 40 else if (state.grade == DriveGrade.A) 20 else 10
        val isPb = state.score > previousBestScore
        val record = TripRecord(
            id = UUID.randomUUID().toString(),
            timestampMs = nowMs,
            score = state.score,
            grade = state.grade.letter,
            tripType = activeTripType.label,
            distanceKm = state.distanceKm,
            durationSec = state.durationSec,
            harshBrakeCount = harshBrakeCount,
            hardLaunchCount = hardLaunchCount,
            cleanStopCount = cleanStopCount,
            smoothnessPct = state.smoothnessPct,
            brakingPct = state.brakingPct,
            consistencyPct = state.consistencyPct,
            finalRank = state.currentRank,
            xpEarned = xpEarned,
            coachingTip = tip,
            isPersonalBest = isPb,
            isDemo = isDemoMode
        )
        return state.copy(lastTrip = record, eventMessage = tip) to record
    }

    private fun buildCoachingTip(state: LiveRunState): String = when {
        harshBrakeCount >= 2 -> "You had $harshBrakeCount hard brakes. Lifting off the throttle earlier will jump you a full grade."
        hardLaunchCount >= 2 -> "Quick starts lowered your score. Keep launches smooth under ~2,200 RPM."
        harshBrakeCount == 1 -> "Only 1 hard brake — one smoother stop away from a spotless run."
        state.grade == DriveGrade.S -> "Textbook smooth driving. Match this pace on your next commute."
        else -> "Great consistency! Keep steady spacing in traffic to lock in Grade S."
    }

    private fun setFeedback(event: FeedbackEvent, message: String, ttlSec: Float) {
        feedback = event
        eventMessage = message
        feedbackTtlSec = ttlSec
    }

    private fun buildState(
        status: RunStatus,
        nowMs: Long,
        isDemoMode: Boolean,
        rivals: List<LeaderboardEntry>
    ): LiveRunState {
        val smoothness = if (sampleCount == 0) 100 else (smoothScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)
        val braking = if (sampleCount == 0) 100 else (brakeScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)
        val consistency = if (sampleCount == 0) 100 else (steadyScoreAccum / sampleCount).roundToInt().coerceIn(0, 100)

        // Direct 0–100 weighted Eco Drive Score minus crisp event penalties
        val rawAvg = (smoothness * 0.40) + (braking * 0.35) + (consistency * 0.25)
        val eventPenalty = (harshBrakeCount * 4) + (hardLaunchCount * 3)
        val score = (rawAvg - eventPenalty).roundToInt().coerceIn(0, 100)
        val grade = DriveGrade.fromScore(score)
        val durationSec = ((nowMs - startTimeMs) / 1000L).toInt().coerceAtLeast(0)

        val sortedRivals = rivals.filterNot { it.isPlayer }.sortedByDescending { it.bestScore }
        val rank = sortedRivals.count { it.bestScore > score } + 1
        val total = sortedRivals.size + 1

        return LiveRunState(
            status = status,
            score = score,
            grade = grade,
            tripType = activeTripType,
            speedKmh = lastSpeedKmh,
            distanceKm = distanceKm,
            durationSec = durationSec,
            ecoBoostPct = score.toFloat(),
            comboMultiplier = 1.0f + (smoothStreakSec / 20f).coerceAtMost(2.0f),
            maxCombo = 1.0f,
            streakSeconds = smoothStreakSec.roundToInt(),
            harshBrakeCount = harshBrakeCount,
            hardLaunchCount = hardLaunchCount,
            cleanStopCount = cleanStopCount,
            smoothnessPct = smoothness,
            brakingPct = braking,
            consistencyPct = consistency,
            currentRank = rank,
            totalDrivers = total,
            feedback = feedback,
            eventMessage = eventMessage,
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
    }
}
