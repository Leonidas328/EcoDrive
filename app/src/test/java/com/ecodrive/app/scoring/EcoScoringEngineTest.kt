package com.ecodrive.app.scoring

import com.ecodrive.app.model.DriveGrade
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TelemetrySample
import com.ecodrive.app.model.TripType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EcoScoringEngineTest {

    @Test
    fun smoothDrivingMaintainsHighGradeS() {
        val engine = EcoScoringEngine()
        engine.start(nowMs = 0L, isDemoMode = true, rivals = emptyList(), targetRivalId = "", tripType = TripType.COMMUTE)

        var state = engine.onSample(
            TelemetrySample(timestampMs = 500L, speedKmh = 48f, longitudinalAccelMs2 = 0.2f, distanceDeltaKm = 0.007f),
            isDemoMode = true,
            rivals = emptyList(),
            targetRivalId = ""
        )
        for (i in 2..20) {
            state = engine.onSample(
                TelemetrySample(timestampMs = i * 500L, speedKmh = 50f, longitudinalAccelMs2 = 0.1f, distanceDeltaKm = 0.007f),
                isDemoMode = true,
                rivals = emptyList(),
                targetRivalId = ""
            )
        }

        assertEquals(RunStatus.ACTIVE, state.status)
        assertTrue("Expected score in 90..100, got ${state.score}", state.score in 90..100)
        assertEquals(DriveGrade.S, state.grade)
        assertEquals(0, state.harshBrakeCount)
        assertTrue("Expected clean streak > 0", state.streakSeconds > 0)
    }

    @Test
    fun harshBrakeDropsScoreCountsEventAndRecordsMarker() {
        val engine = EcoScoringEngine()
        engine.start(nowMs = 0L, isDemoMode = true, rivals = emptyList(), targetRivalId = "", tripType = TripType.CITY)

        for (i in 1..20) {
            engine.onSample(
                TelemetrySample(timestampMs = i * 500L, speedKmh = 55f, longitudinalAccelMs2 = 0.15f, distanceDeltaKm = 0.008f),
                isDemoMode = true,
                rivals = emptyList(),
                targetRivalId = ""
            )
        }
        val beforeBrake = engine.onSample(
            TelemetrySample(timestampMs = 10500L, speedKmh = 55f, longitudinalAccelMs2 = 0.0f, distanceDeltaKm = 0.008f),
            isDemoMode = true,
            rivals = emptyList(),
            targetRivalId = ""
        )

        val afterBrake = engine.onSample(
            TelemetrySample(timestampMs = 11000L, speedKmh = 36f, longitudinalAccelMs2 = -4.2f, distanceDeltaKm = 0.005f),
            isDemoMode = true,
            rivals = emptyList(),
            targetRivalId = ""
        )

        assertEquals(FeedbackEvent.HARSH_BRAKE, afterBrake.feedback)
        assertEquals(1, afterBrake.harshBrakeCount)
        assertTrue("Score should drop after harsh brake", afterBrake.score < beforeBrake.score)
        assertTrue("Event message should explain harsh brake", afterBrake.eventMessage.contains("Hard brake", ignoreCase = true))
        assertTrue("Sparkline history should record samples", afterBrake.recentQualityHistory.isNotEmpty())
        assertTrue("Harsh event index should be recorded", afterBrake.harshEventIndices.isNotEmpty())

        val (_, record) = engine.finish(12000L, true, emptyList(), "", previousBestScore = 0)
        assertTrue("Trip report should include coaching tip", record.coachingTip.isNotBlank())
        assertTrue("First completed trip should be Personal Best", record.isPersonalBest)
    }
}
