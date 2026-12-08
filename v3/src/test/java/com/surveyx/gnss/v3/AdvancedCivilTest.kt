package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class AdvancedCivilTest {
 @Test fun roadOffsetAndProfile(){
    val r=RoadAlignment(listOf(LevelPoint(0.0,0.0,100.0),LevelPoint(0.0,100.0,110.0)),1000.0)
    val p=r.at(1050.0,5.0,-2.0)
    assertEquals(5.0,p.coordinate.e,1e-9);assertEquals(50.0,p.coordinate.n,1e-9);assertEquals(104.9,p.coordinate.h,1e-9)
    assertEquals(1050.0,r.project(GridPoint(5.0,50.0)).chainage,1e-9)
    assertEquals(1100.0,r.sample(30.0).last().chainage,1e-9)
 }
 @Test fun mixedCrossSection(){val a=AdvancedCivil.crossSection(listOf(0.0 to 2.0,4.0 to -2.0));assertEquals(2.0,a.cut,1e-9);assertEquals(2.0,a.fill,1e-9)}
 @Test fun averageEndArea(){val a=AdvancedCivil.endArea(listOf(SectionArea(0.0,2.0,4.0),SectionArea(10.0,6.0,8.0)));assertEquals(40.0,a.cut,1e-9);assertEquals(60.0,a.fill,1e-9)}
 @Test fun mixedTriangle(){val t=Triangle(LevelPoint(0.0,0.0,2.0),LevelPoint(2.0,0.0,-2.0),LevelPoint(0.0,2.0,0.0));val v=AdvancedCivil.triangleVolume(t);assertEquals(2.0/3,v.cut,1e-9);assertEquals(2.0/3,v.fill,1e-9)}
 @Test fun contourInterpolation(){val t=Triangle(LevelPoint(0.0,0.0,0.0),LevelPoint(10.0,0.0,10.0),LevelPoint(0.0,10.0,0.0));val c=AdvancedCivil.contours(listOf(t),5.0).single{it.elevation==5.0};assertEquals(5.0,c.a.e,1e-9);assertEquals(5.0,c.b.e,1e-9);assertEquals(5.0,kotlin.math.abs(c.a.n-c.b.n),1e-9)}
 @Test(expected=IllegalArgumentException::class) fun duplicateOffsets(){AdvancedCivil.crossSection(listOf(1.0 to 1.0,1.0 to 2.0))}
}
