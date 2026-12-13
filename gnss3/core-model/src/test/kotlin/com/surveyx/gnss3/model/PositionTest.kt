package com.surveyx.gnss3.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionTest {
    @Test fun ggaQuality() {
        assertEquals(FixQuality.RTK_FIX, FixQuality.fromGga(4))
        assertEquals(FixQuality.RTK_FLOAT, FixQuality.fromGga(5))
        assertEquals(FixQuality.SINGLE, FixQuality.fromGga(1))
        assertEquals(FixQuality.NONE, FixQuality.fromGga(0))
        assertEquals(FixQuality.NONE, FixQuality.fromGga(null))
    }

    @Test fun chipInPlainWords() {
        assertEquals("No position", PositionStatus().chipText())
        assertEquals("RTK fix · 1.2 cm", PositionStatus(FixQuality.RTK_FIX, 0.012).chipText())
        assertEquals("Phone GPS · 4.0 m", PositionStatus(FixQuality.PHONE, 4.0).chipText())
        assertEquals("Phone GPS · 12 m", PositionStatus(FixQuality.PHONE, 12.4).chipText())
    }

    @Test fun explanationsSayWhatToDo() {
        assertTrue(PositionStatus(FixQuality.RTK_FLOAT).explanation().contains("Wait for RTK fix"))
        assertTrue(PositionStatus(FixQuality.RTK_FIX, correctionAgeS = 12.0).explanation().contains("12 s old"))
        assertTrue(!PositionStatus(FixQuality.RTK_FIX, correctionAgeS = 1.0).explanation().contains("old"))
    }

    @Test fun codes() {
        assertEquals("EP-L", normaliseCode(" ep-l "))
        assertNull(normaliseCode("road edge"))
        assertNull(normaliseCode(""))
        assertEquals(12, DEFAULT_CODES.size)
        assertEquals(8, DEFAULT_CODES.count { it.isLine })
    }
}
