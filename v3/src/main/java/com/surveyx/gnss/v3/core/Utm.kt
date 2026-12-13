package com.surveyx.gnss.v3.core
import kotlin.math.*
data class UtmCoordinate(val easting:Double,val northing:Double,val zone:Int,val north:Boolean) {
    val epsg:Int get() = (if(north) 32600 else 32700)+zone
}
object Utm {
    fun zone(lat:Double,lon:Double):Int {
        require(lat.isFinite() && lon.isFinite() && lat in -80.0..84.0 && lon in -180.0..180.0)
        if(lat>=56 && lat<64 && lon>=3 && lon<12) return 32
        if(lat>=72 && lat<84 && lon>=0 && lon<42) return when { lon<9 ->31;lon<21 ->33;lon<33 ->35;else ->37 }
        return (floor((lon+180)/6).toInt()+1).coerceIn(1,60)
    }
    /**
     * Grid coordinates of [lat],[lon]. With no [inZone], in the zone the position falls in. With
     * [inZone] (a project's zone), in that zone and hemisphere, so a survey near a zone boundary
     * stays on one grid; refused more than 9° (one and a half zones) from that zone's central
     * meridian, where the grid's scale error grows too large.
     */
    fun project(lat:Double,lon:Double,inZone:Int?=null,north:Boolean=lat>=0):UtmCoordinate {
        val z=if(inZone==null) zone(lat,lon) else {
            require(inZone in 1..60 && lat.isFinite() && lon.isFinite() && lat in -80.0..84.0 && lon in -180.0..180.0)
            inZone
        }
        var dLon=lon-(z*6-183)
        if(dLon>180) dLon-=360
        if(dLon< -180) dLon+=360
        require(abs(dLon)<=9){"Position is too far from UTM zone $z"}
        val phi=Math.toRadians(lat);val delta=Math.toRadians(dLon)
        val a=6378137.0;val f=1/298.257223563;val e2=f*(2-f);val ep=e2/(1-e2);val k=.9996
        val n=a/sqrt(1-e2*sin(phi).pow(2));val t=tan(phi).pow(2);val c=ep*cos(phi).pow(2);val aa=cos(phi)*delta
        val m=a*((1-e2/4-3*e2.pow(2)/64-5*e2.pow(3)/256)*phi-(3*e2/8+3*e2.pow(2)/32+45*e2.pow(3)/1024)*sin(2*phi)+(15*e2.pow(2)/256+45*e2.pow(3)/1024)*sin(4*phi)-35*e2.pow(3)/3072*sin(6*phi))
        val east=500000+k*n*(aa+(1-t+c)*aa.pow(3)/6+(5-18*t+t*t+72*c-58*ep)*aa.pow(5)/120)
        val northing=k*(m+n*tan(phi)*(aa.pow(2)/2+(5-t+9*c+4*c*c)*aa.pow(4)/24+(61-58*t+t*t+600*c-330*ep)*aa.pow(6)/720))+(if(north) 0.0 else 10000000.0)
        return UtmCoordinate(east,northing,z,north)
    }
}
data class Satellite(val constellation:String,val id:Int,val azimuth:Float,val elevation:Float,val cn0:Float,val used:Boolean)
data class PhoneGnssState(
    val running:Boolean=false,
    val message:String="GNSS engine not connected",
    val position:PositionStatus=PositionStatus(),
    val satellites:List<Satellite> = emptyList(),
    val satelliteStatusAvailable:Boolean=false
)
fun freshFix(ageNanos:Long):Boolean=ageNanos in 0..10_000_000_000L
