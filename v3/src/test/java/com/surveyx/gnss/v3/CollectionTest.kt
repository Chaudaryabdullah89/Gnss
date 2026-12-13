package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class CollectionTest {
    private fun p(t:Long,e:Double=100.0)=PositionStatus(fix=FixState.PHONE,easting=e,northing=200.0,horizontalAccuracy=3.0,crs="EPSG:32643",timestampMillis=t)
    @Test fun averageDistinct(){val a=CollectionRules.average(listOf(p(1000),p(2000,104.0)));assertEquals(102.0,a.easting!!,.0001);assertNull(a.elevation);assertEquals(3.0,a.horizontalAccuracy!!,.0001)}
    @Test(expected=IllegalArgumentException::class) fun stale(){CollectionRules.validate(p(1000),null,10.0,12000)}
    @Test(expected=IllegalArgumentException::class) fun wrongZone(){CollectionRules.validate(p(1000),"EPSG:32642",10.0,2000)}
    @Test(expected=IllegalArgumentException::class) fun unknownAccuracy(){CollectionRules.validate(p(1000).copy(horizontalAccuracy=null),null,10.0,2000)}
    @Test(expected=IllegalArgumentException::class) fun duplicate(){CollectionRules.average(listOf(p(1000),p(1000)))}
    @Test fun uniqueNames(){val point=SurveyPoint("key","P001","",100.0,200.0,null,3.0,"EPSG:32643",1000,1,true);assertEquals("P002",CollectionRules.nextName(LocalProject("p","Site",points=listOf(point)),"P"))}
    @Test fun nextZoneJoinsProjectZone(){
        // a fix just over the boundary into zone 43, in a project already in zone 42
        val own=Utm.project(30.0,72.01)
        val fix=p(1000).copy(easting=own.easting,northing=own.northing,latitude=30.0,longitude=72.01)
        val q=CollectionRules.inProjectZone(fix,"EPSG:32642")
        assertEquals("EPSG:32642",q.crs);assertEquals(790374.798,q.easting!!,.01)
        CollectionRules.validate(q,"EPSG:32642",10.0,2000)
    }
    @Test fun unchangedWithoutLatLonOrProjectZone(){
        assertEquals(p(1000),CollectionRules.inProjectZone(p(1000),"EPSG:32642"))
        assertEquals(p(1000),CollectionRules.inProjectZone(p(1000),null))
    }
}
