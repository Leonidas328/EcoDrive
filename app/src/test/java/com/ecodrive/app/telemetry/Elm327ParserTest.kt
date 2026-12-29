package com.ecodrive.app.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class Elm327ParserTest {

    @Test
    fun parsesSpeedRpmThrottleAndSoc() {
        assertEquals(60f, Elm327Parser.parseSpeedKmh("41 0D 3C >")!!, 0.01f)
        assertEquals(2000, Elm327Parser.parseRpm("41 0C 1F 40"))
        assertEquals(50.2f, Elm327Parser.parseThrottlePct("41 11 80")!!, 0.2f)
        assertEquals(78.4f, Elm327Parser.parseBatterySocPct("41 5B C8")!!, 0.2f)
    }

    @Test
    fun rejectsMalformedFrames() {
        assertNull(Elm327Parser.parseSpeedKmh("NO DATA"))
        assertNull(Elm327Parser.parseRpm("41 0C 1F"))
        assertNotNull(SimulatedObdAdapter().pollSnapshot(1000L).batterySocPct)
    }
}
