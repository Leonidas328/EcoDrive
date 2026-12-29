package com.ecodrive.app.scoring

import com.ecodrive.app.data.LocalLeaderboardRepository
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TelemetrySample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EcoScoringEngineTest {

    @Test
    fun smoothDrivingBuildsComboAndEcoBoost() {
        val engine = EcoScoringEngine()
        val rivals = LocalLeaderboardRepository.seededRivals
        engine.start(nowMs = 0L, isDemoMode = true, rivals = rivals, targetRivalId = "rival_viper")

        var state = engine.onSample(
            TelemetrySample(timestampMs = 500L, speedKmh = 48f, longitudinalAccelMs2 = 0.2f, distanceDeltaKm = 0.007f),
            isDemoMode = true,
            rivals = rivals,
            targetRivalId = "rival_viper"
        )
        for (i in 2..20) {
            state = engine.onSample(
                TelemetrySample(timestampMs = i * 500L, speedKmh = 50f, longitudinalAccelMs2 = 0.1f, distanceDeltaKm = 0.007f),
                isDemoMode = true,
                rivals = rivals,
                targetRivalId = "rival_viper"
            )
        }

        assertEquals(RunStatus.ACTIVE, state.status)
        assertTrue("Expected score > 0, got ${state.score}", state.score > 0)
        assertTrue("Expected combo > 1.0, got ${state.comboMultiplier}", state.comboMultiplier > 1.0f)
        assertTrue("Expected eco boost to climb, got ${state.ecoBoostPct}", state.ecoBoostPct > 40f)
        assertTrue("Expected high smoothness, got ${state.smoothnessPct}", state.smoothnessPct >= 95)
    }

    @Test
    fun harshBrakeDropsComboAndSetsFeedback() {
        val engine = EcoScoringEngine()
        val rivals = LocalLeaderboardRepository.seededRivals
        engine.start(nowMs = 0L, isDemoMode = true, rivals = rivals, targetRivalId = "rival_viper")

        for (i in 1..25) {
            engine.onSample(
                TelemetrySample(timestampMs = i * 500L, speedKmh = 55f, longitudinalAccelMs2 = 0.15f, distanceDeltaKm = 0.008f),
                isDemoMode = true,
                rivals = rivals,
                targetRivalId = "rival_viper"
            )
        }
        val beforeBrake = engine.onSample(
            TelemetrySample(timestampMs = 13000L, speedKmh = 55f, longitudinalAccelMs2 = 0.0f, distanceDeltaKm = 0.008f),
            isDemoMode = true,
            rivals = rivals,
            targetRivalId = "rival_viper"
        )

        val afterBrake = engine.onSample(
            TelemetrySample(timestampMs = 13500L, speedKmh = 36f, longitudinalAccelMs2 = -4.2f, distanceDeltaKm = 0.005f),
            isDemoMode = true,
            rivals = rivals,
            targetRivalId = "rival_viper"
        )

        assertEquals(FeedbackEvent.HARSH_BRAKE, afterBrake.feedback)
        assertTrue("Combo should drop after harsh brake", afterBrake.comboMultiplier < beforeBrake.comboMultiplier)
        assertTrue("Boost should drop after harsh brake", afterBrake.ecoBoostPct < beforeBrake.ecoBoostPct)
        assertTrue("Sparkline history should record samples", afterBrake.recentQualityHistory.isNotEmpty())
        assertTrue("Harsh event index should be recorded", afterBrake.harshEventIndices.isNotEmpty())
    }
}
