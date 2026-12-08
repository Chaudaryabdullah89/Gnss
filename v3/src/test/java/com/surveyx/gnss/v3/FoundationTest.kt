package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class FoundationTest {
    @Test fun initialPositionDoesNotInventMeasurements() {
        val p = PositionStatus()
        assertEquals(FixState.NO_FIX,p.fix)
        assertNull(p.easting); assertNull(p.northing); assertNull(p.elevation)
        assertNull(p.horizontalAccuracy); assertNull(p.satellites)
        assertFalse(BuildStage.hardwareAvailable)
    }
    @Test fun unknownPreferenceFallsBackSafely() {
        assertEquals(Appearance.SYSTEM,Appearance.fromStored(null))
        assertEquals(Appearance.SYSTEM,Appearance.fromStored("invalid"))
        Appearance.entries.forEach { assertEquals(it,Appearance.fromStored(it.name)) }
    }
    @Test fun allFiveDestinationsAreUnique() {
        assertEquals(5,Destination.entries.size)
        assertEquals(5,Destination.entries.map { it.label }.toSet().size)
    }
}
