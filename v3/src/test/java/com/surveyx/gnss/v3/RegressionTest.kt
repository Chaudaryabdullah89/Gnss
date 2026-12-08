package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class RegressionTest {
 @Test fun invalidCoordinateRejected(){
    val p=PositionStatus(fix=FixState.PHONE,easting=-1.0,northing=3600000.0,horizontalAccuracy=1.0,crs="EPSG:32643",timestampMillis=1000)
    assertTrue(runCatching{CollectionRules.validate(p,null,2.0,1000)}.isFailure)
 }
 @Test fun invalidCrsRejected(){
    val p=PositionStatus(fix=FixState.PHONE,easting=500000.0,northing=3600000.0,horizontalAccuracy=1.0,crs="EPSG:4326",timestampMillis=1000)
    assertTrue(runCatching{CollectionRules.validate(p,null,2.0,1000)}.isFailure)
 }
 @Test fun mixedSourcesRejected(){
    val p=PositionStatus(fix=FixState.FIXED,easting=500000.0,northing=3600000.0,horizontalAccuracy=.01,crs="EPSG:32643",timestampMillis=1000,source="Receiver")
    assertTrue(runCatching{CollectionRules.average(listOf(p,p.copy(source="Phone",timestampMillis=2000)))}.isFailure)
 }
 @Test fun emptyProjectBackup(){val s=LocalSurvey();Interchange.validate(s);assertEquals(s,Interchange.mergeCopies(s,s))}
}
