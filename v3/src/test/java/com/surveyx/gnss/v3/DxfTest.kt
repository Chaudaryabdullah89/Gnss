package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class DxfTest {
 @Test fun lineAndUnsupportedArc(){
    val text=listOf("0","SECTION","2","ENTITIES","0","LINE","8","ROAD","10","100","20","200","11","110","21","220","0","ARC","8","ARC","0","ENDSEC","0","EOF").joinToString("\n")
    val d=Dxf.parse(text)
    assertEquals(1,d.shapes.size);assertEquals(1,d.skipped)
    assertEquals("ROAD",d.shapes.single().layer);assertEquals(GridPoint(110.0,220.0),d.shapes.single().vertices.last())
 }
 @Test(expected=IllegalArgumentException::class) fun incomplete(){Dxf.parse("0\nSECTION\n2\nENTITIES")}
}
