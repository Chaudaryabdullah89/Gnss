package com.surveyx.gnss.v3.core
import kotlin.math.*
data class GeographicPoint(val latitude:Double,val longitude:Double)
object UtmInverse {
    fun convert(e:Double,n:Double,crs:String):GeographicPoint {
        require(Interchange.validCrs(crs)&&e.isFinite()&&n.isFinite()&&e in 100000.0..900000.0&&n in 0.0..10000000.0){"Coordinate outside supported UTM range"}
        val epsg=crs.substringAfter(':').toInt()
        val zone=epsg%100
        val a=6378137.0;val f=1/298.257223563;val e2=f*(2-f);val ep=e2/(1-e2);val k=.9996
        val m=(n-if(epsg/100==327)10000000.0 else 0.0)/k
        val mu=m/(a*(1-e2/4-3*e2.pow(2)/64-5*e2.pow(3)/256))
        val q=(1-sqrt(1-e2))/(1+sqrt(1-e2))
        val phi=mu+(3*q/2-27*q.pow(3)/32)*sin(2*mu)+(21*q*q/16-55*q.pow(4)/32)*sin(4*mu)+151*q.pow(3)/96*sin(6*mu)+1097*q.pow(4)/512*sin(8*mu)
        require(abs(phi)<PI/2){"Invalid latitude"}
        val c=ep*cos(phi).pow(2);val t=tan(phi).pow(2)
        val r=a*(1-e2)/(1-e2*sin(phi).pow(2)).pow(1.5)
        val v=a/sqrt(1-e2*sin(phi).pow(2));val d=(e-500000)/(v*k)
        val lat=Math.toDegrees(phi-v*tan(phi)/r*(d*d/2-(5+3*t+10*c-4*c*c-9*ep)*d.pow(4)/24+(61+90*t+298*c+45*t*t-252*ep-3*c*c)*d.pow(6)/720))
        val lon=zone*6-183+Math.toDegrees((d-(1+2*t+c)*d.pow(3)/6+(5-2*c+28*t-3*c*c+8*ep+24*t*t)*d.pow(5)/120)/cos(phi))
        require(lat.isFinite()&&lon.isFinite()&&lat in -80.00001..84.00001&&lon in -180.00001..180.00001){"Coordinate outside supported geographic range"}
        return GeographicPoint(lat.coerceIn(-80.0,84.0),lon.coerceIn(-180.0,180.0))
    }
}
