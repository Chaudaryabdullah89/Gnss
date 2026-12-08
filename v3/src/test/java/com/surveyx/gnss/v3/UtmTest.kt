package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class UtmTest {
 @Test fun centralMeridian(){ val p=Utm.project(0.0,75.0);assertEquals(43,p.zone);assertEquals(500000.0,p.easting,.001);assertEquals(0.0,p.northing,.001);assertEquals(32643,p.epsg) }
 @Test fun zoneExceptions(){assertEquals(32,Utm.zone(60.0,5.0));assertEquals(33,Utm.zone(78.0,20.0));assertEquals(60,Utm.zone(0.0,180.0))}
 @Test fun staleFix(){assertTrue(freshFix(0));assertFalse(freshFix(-1));assertFalse(freshFix(10_000_000_001L))}
 @Test fun southernHemisphere(){assertEquals(32743,Utm.project(-10.0,75.0).epsg)}
 @Test(expected=IllegalArgumentException::class) fun polarLimit(){Utm.project(85.0,75.0)}
}
