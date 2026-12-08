package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class SurveyMapTest {
    @Test fun northUpAndRoundTrip() {
        val v=MapViewport(GridPoint(500000.0,3600000.0),2.0)
        val p=GridPoint(500010.0,3600020.0)
        val pixel=v.toPixel(p,400.0,300.0)
        assertEquals(220.0,pixel.x,.0001);assertEquals(110.0,pixel.y,.0001)
        assertEquals(p,v.toGrid(pixel,400.0,300.0))
    }
    @Test fun zoomAnchorIsStable() {
        val v=MapViewport(GridPoint(100.0,200.0),2.0);val anchor=MapPixel(120.0,75.0)
        val p=v.toGrid(anchor,400.0,300.0)
        val next=v.transform(anchor,10.0,20.0,3.0,400.0,300.0)
        val moved=next.toPixel(p,400.0,300.0)
        assertEquals(130.0,moved.x,.0001);assertEquals(95.0,moved.y,.0001)
    }
    @Test fun fitIncludesPoints() {
        val p=listOf(GridPoint(10.0,20.0),GridPoint(100.0,500.0));val v=MapViewport.fit(p,400.0,300.0)
        assertTrue(p.all{v.toPixel(it,400.0,300.0).let{x->x.x in 0.0..400.0 && x.y in 0.0..300.0}})
    }
    @Test fun incompatibleCrsNotPlotted() {
        val project=LocalProject("p","Site",crs="EPSG:32643")
        assertNull(SurveyMap.live(project,PositionStatus(fix=FixState.PHONE,easting=10.0,northing=20.0,crs="EPSG:32642")))
        assertNotNull(SurveyMap.live(project,PositionStatus(fix=FixState.PHONE,easting=10.0,northing=20.0,crs="EPSG:32643")))
    }
    @Test fun deletedPointsExcluded() {
        val a=SurveyPoint("a","A","",100.0,200.0,null,3.0,"EPSG:32643",1,1)
        assertEquals(listOf(a),SurveyMap.points(LocalProject("p","Site",crs=a.crs,points=listOf(a,a.copy(key="b",deleted=true),a.copy(key="c",crs="EPSG:32642")))))
    }
}
