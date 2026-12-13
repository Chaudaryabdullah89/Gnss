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
 @Test fun projectZoneAcrossBoundary(){
  // 72.01° E is in zone 43; a project already in zone 42 keeps it, and it converts back exactly
  val own=Utm.project(30.0,72.01);assertEquals(43,own.zone)
  val kept=Utm.project(30.0,72.01,42);assertEquals(42,kept.zone);assertEquals(32642,kept.epsg)
  assertEquals(790374.798,kept.easting,.01);assertEquals(3322601.237,kept.northing,.01)
  val back=UtmInverse.convert(kept.easting,kept.northing,"EPSG:32642")
  assertEquals(30.0,back.latitude,1e-8);assertEquals(72.01,back.longitude,1e-8)
 }
 @Test fun ownZoneUnchanged(){val a=Utm.project(25.3,51.4);val b=Utm.project(25.3,51.4,a.zone);assertEquals(a.easting,b.easting,1e-9);assertEquals(a.northing,b.northing,1e-9)}
 @Test(expected=IllegalArgumentException::class) fun tooFarFromProjectZone(){Utm.project(30.0,80.0,42)}
}
