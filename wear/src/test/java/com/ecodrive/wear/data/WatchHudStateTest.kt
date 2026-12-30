package com.ecodrive.wear.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchHudStateTest {

    @Test
    fun decodesLiveStatePayloadWithGradeAndEvents() {
        val json = """
            {
              "status": "ACTIVE",
              "score": 86,
              "grade": "A",
              "harshBrakeCount": 1,
              "speedKmh": 52.5,
              "ecoBoostPct": 86.0,
              "comboMultiplier": 1.8,
              "currentRank": 1,
              "totalDrivers": 1,
              "feedback": "HARSH_BRAKE",
              "feedbackLabel": "Hard brake detected",
              "isDemoMode": true,
              "callsign": "Driver",
              "updatedAtMs": 123456
            }
        """.trimIndent()

        val state = WatchHudState.fromJson(json, connected = true)
        assertNotNull(state)
        assertTrue(state!!.isActive)
        assertEquals(86, state.score)
        assertEquals("A", state.grade)
        assertEquals(1, state.harshBrakeCount)
        assertEquals("HARSH_BRAKE", state.feedback)
    }
}
