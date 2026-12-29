package com.ecodrive.app.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectorSplitEngineTest {

    @Test
    fun emitsSplitsAndCumulativeGhostDeltaAsCheckpointsPass() {
        val engine = SectorSplitEngine()
        assertNull(engine.onProgress(totalDistanceKm = 0.10f, currentScore = 100))

        val split1 = engine.onProgress(totalDistanceKm = 0.26f, currentScore = 320)
        assertNotNull(split1)
        assertEquals(1, split1!!.sectorIndex)
        assertEquals(320, split1.playerScore)
        assertEquals(280, split1.ghostScore)
        assertEquals(40, split1.deltaPts)

        val split2 = engine.onProgress(totalDistanceKm = 0.62f, currentScore = 700)
        assertNotNull(split2)
        assertEquals(2, split2!!.sectorIndex)
        assertEquals(380, split2.playerScore)
        assertEquals(-40, split2.deltaPts)
        assertEquals(0, engine.liveGhostDelta())
    }

    @Test
    fun haversineCalculatesReasonableDistance() {
        val meters = SectorSplitEngine.haversineMeters(28.6139, 77.2090, 28.6149, 77.2090)
        assertTrue("Expected ~111 m for 0.001 deg latitude, got $meters", meters in 105.0..118.0)
    }
}
