package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class EngineeringTest {
    private fun p(e:Double,n:Double)=GridPoint(e,n)
    @Test fun inverseAndForward(){
        val r=Engineering.inverse(p(100.0,200.0),p(103.0,204.0),10.0,22.0)
        assertEquals(5.0,r.distance,1e-9);assertEquals(13.0,r.slope!!,1e-9)
        val f=Engineering.forward(p(100.0,200.0),r.distance,r.bearing!!)
        assertEquals(103.0,f.e,1e-9);assertEquals(204.0,f.n,1e-9)
        assertNull(Engineering.inverse(p(1.0,1.0),p(1.0,1.0)).bearing)
    }
    @Test fun areaAtUtmOrigin(){
        val a=Engineering.polygon(listOf(p(500000.0,3600000.0),p(500010.0,3600000.0),p(500010.0,3600020.0),p(500000.0,3600020.0)))
        assertEquals(200.0,a.area,1e-9);assertEquals(60.0,a.perimeter,1e-9)
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsCrossedPolygon(){Engineering.polygon(listOf(p(0.0,0.0),p(10.0,10.0),p(0.0,10.0),p(10.0,0.0)))}
    @Test fun intersections(){
        val v=Engineering.lineIntersection(p(0.0,0.0),p(10.0,10.0),p(0.0,10.0),p(10.0,0.0))
        assertEquals(5.0,v.e,1e-9);assertEquals(5.0,v.n,1e-9)
        val c=Engineering.circles(p(0.0,0.0),5.0,p(6.0,0.0),5.0)
        assertEquals(2,c.size);assertEquals(3.0,c[0].e,1e-9);assertEquals(4.0,kotlin.math.abs(c[0].n),1e-9)
        assertEquals(1,Engineering.circles(p(0.0,0.0),5.0,p(10.0,0.0),5.0).size)
    }
    @Test fun rightOffset(){val r=Engineering.lineOffset(p(0.0,0.0),p(0.0,10.0),p(3.0,4.0));assertEquals(4.0,r.chainage,1e-9);assertEquals(3.0,r.offsetRight,1e-9)}
    @Test fun traverseCloses(){
        val t=Engineering.bowditch(p(0.0,0.0),p(10.0,10.0),listOf(TraverseLeg(10.0,0.0),TraverseLeg(11.0,90.0)))
        assertEquals(1.0,t.closure,1e-9);assertEquals(21.0,t.ratio!!,1e-9);assertEquals(10.0,t.adjusted.last().e,1e-9);assertEquals(10.0,t.adjusted.last().n,1e-9)
    }
    @Test fun similarityRotationAndScale(){
        val fit=Engineering.calibration(listOf(CalibrationPair(p(0.0,0.0),p(100.0,200.0)),CalibrationPair(p(10.0,0.0),p(100.0,220.0)),CalibrationPair(p(0.0,10.0),p(80.0,200.0))))
        assertEquals(2.0,fit.scale,1e-9);assertEquals(90.0,fit.rotationDegrees,1e-9);assertEquals(0.0,fit.rms,1e-9)
        val t=fit.apply(p(5.0,5.0));assertEquals(90.0,t.e,1e-9);assertEquals(210.0,t.n,1e-9)
    }
}
