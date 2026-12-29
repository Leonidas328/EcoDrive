package com.ecodrive.wear.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchHudStateTest {

    @Test
    fun decodesLiveStatePayloadWithPodium() {
        val json = """
            {
              "status": "ACTIVE",
              "score": 4320,
              "speedKmh": 62.5,
              "ecoBoostPct": 84.0,
              "comboMultiplier": 3.2,
              "currentRank": 4,
              "totalDrivers": 8,
              "nextRivalCallsign": "NightShift",
              "gapToNextRival": 1960,
              "feedback": "BOOST_READY",
              "feedbackLabel": "ECO BOOST",
              "isDemoMode": true,
              "callsign": "PLAYER_1",
              "updatedAtMs": 123456,
              "podium": [
                {"rank": 1, "callsign": "ViperZero", "score": 9840, "isPlayer": false},
                {"rank": 2, "callsign": "ApexEcho", "score": 8620, "isPlayer": false},
                {"rank": 3, "callsign": "NeonLeaf", "score": 7450, "isPlayer": false}
              ]
            }
        """.trimIndent()

        val state = WatchHudState.fromJson(json, connected = true)
        assertNotNull(state)
        assertTrue(state!!.isActive)
        assertEquals(4320, state.score)
        assertEquals(4, state.currentRank)
        assertEquals("NightShift", state.nextRivalCallsign)
        assertEquals("BOOST_READY", state.feedback)
        assertEquals(3, state.podium.size)
        assertEquals("ViperZero", state.podium[0].callsign)
    }
}
