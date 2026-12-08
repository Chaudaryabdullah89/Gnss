package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class InterchangeTest {
 @Test fun quotedCsv(){assertEquals(listOf(listOf("a,b","x\"y","z")),Interchange.csvRows("\"a,b\",\"x\"\"y\",z\r\n"))}
 @Test fun formats(){
    val p=Interchange.importPoints("P1,3600000,500000,100,ROAD",PointFormat.PNEZD,"EPSG:32643","Site")
    assertEquals(500000.0,p.points.single().e,0.0);assertNull(p.points.single().accuracy)
    val q=Interchange.importPoints(Interchange.export(p,PointFormat.CSV),PointFormat.CSV,"EPSG:32643","Copy")
    assertEquals("ROAD",q.points.single().code);assertEquals(3600000.0,q.points.single().n,0.0)
 }
 @Test fun restoreKeepsProjects(){
    val p=Interchange.importPoints("500000 3600000 100",PointFormat.XYZ,"EPSG:32643","Site")
    val s=LocalSurvey(listOf(p),p.key);val r=Interchange.mergeCopies(s,s)
    assertEquals(2,r.projects.size);assertNotEquals(p.key,r.activeKey)
 }
 @Test fun inverseRoundTrip(){
    for(pair in listOf(32.5 to 73.0,-33.9 to 151.2,0.0 to 75.0)){
        val u=Utm.project(pair.first,pair.second);val g=UtmInverse.convert(u.easting,u.northing,"EPSG:"+u.epsg)
        assertEquals(pair.first,g.latitude,1e-6);assertEquals(pair.second,g.longitude,1e-6)
    }
 }
 @Test(expected=IllegalArgumentException::class) fun duplicateIds(){Interchange.importPoints("P1,500000,3600000,100,A\np1,500001,3600001,101,B",PointFormat.PENZD,"EPSG:32643","Site")}
}
