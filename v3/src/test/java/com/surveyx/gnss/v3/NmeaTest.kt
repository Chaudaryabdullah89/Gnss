package com.surveyx.gnss.v3
import com.surveyx.gnss.v3.core.*
import org.junit.Assert.*
import org.junit.Test
class NmeaTest {
    private fun line(body:String)="$"+body+"*"+body.fold(0){a,c->a xor c.code}.toString(16).padStart(2,'0')
    @Test fun fixedAndMatchedAccuracy(){
        val g=Nmea.gga(line("GNGGA,123519.00,4807.038,N,01131.000,E,4,08,0.9,545.4,M,46.9,M,1.2,0000"))!!
        val s=Nmea.gst(line("GNGST,123519.00,1,1,1,0,0.03,0.04,0.06"))!!
        val p=Nmea.position(g,s,1000)
        assertEquals(FixState.FIXED,p.fix);assertEquals(.05,p.horizontalAccuracy!!,1e-9);assertEquals(592.3,p.elevation!!,1e-9)
        assertNull(Nmea.position(g,s.copy(utc="123520"),1000).horizontalAccuracy)
    }
    @Test fun badChecksum(){assertNull(Nmea.gga("$"+"GPGGA,123519,4807.038,N,01131.000,E,4,08,0.9,545.4,M,46.9,M,,*00"))}
    @Test fun noFix(){val g=Nmea.gga(line("GNGGA,123519,,,,,0,00,,,,,,,")).let{requireNotNull(it)};assertEquals(FixState.NO_FIX,Nmea.position(g,null,1000).fix)}
    @Test(expected=IllegalArgumentException::class) fun cleartextCredentials(){Caster("example.com",2101,"M","u","p",false,false).validate()}
}
