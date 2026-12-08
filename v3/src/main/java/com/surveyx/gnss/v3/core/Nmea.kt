package com.surveyx.gnss.v3.core
import kotlin.math.hypot
data class Gga(val utc:String,val fix:FixState,val lat:Double?,val lon:Double?,val satellites:Int?,val hdop:Double?,val height:Double?,val correctionAge:Double?,val raw:String)
data class Gst(val utc:String,val horizontal:Double?,val vertical:Double?)
object Nmea {
    fun fields(line:String):List<String>? {
        if(line.length !in 7..300 || !line.startsWith("$") || line[line.length-3]!='*')return null
        val expected=line.takeLast(2).toIntOrNull(16)?:return null
        val body=line.substring(1,line.length-3)
        if(body.any{it.code !in 32..126} || body.fold(0){a,c->a xor c.code}!=expected)return null
        return body.split(',')
    }
    private fun number(s:String?):Double?=s?.toDoubleOrNull()?.takeIf{it.isFinite()}
    private fun coord(value:String?,hemisphere:String?,latitude:Boolean):Double? {
        val v=number(value)?:return null
        if(v<0 || hemisphere !in (if(latitude)listOf("N","S")else listOf("E","W")))return null
        val deg=(v/100).toInt();val min=v-deg*100
        if(min !in 0.0..<60.0)return null
        val result=deg+min/60
        if(result>(if(latitude)90 else 180))return null
        return if(hemisphere=="S" || hemisphere=="W")-result else result
    }
    private fun validUtc(s:String):Boolean {
        if(!s.matches(Regex("[0-9]{6}(\\.[0-9]+)?")))return false
        return s.take(2).toInt()<24 && s.substring(2,4).toInt()<60 && s.substring(4).toDouble()<61
    }
    fun sameEpoch(a:String,b:String):Boolean = validUtc(a) && validUtc(b) && a.toDouble()==b.toDouble()
    fun gga(line:String):Gga? {
        val f=fields(line)?:return null
        if(f.size<15 || !f[0].matches(Regex("[A-Z]{2}GGA")) || !validUtc(f[1]))return null
        val fix=when(f[6].toIntOrNull()){1->FixState.SINGLE;2->FixState.DGNSS;4->FixState.FIXED;5->FixState.FLOAT;else->FixState.NO_FIX}
        val lat=coord(f[2],f[3],true);val lon=coord(f[4],f[5],false)
        if(fix!=FixState.NO_FIX && (lat==null||lon==null))return null
        val h=number(f[9]);val geoid=number(f[11])
        return Gga(f[1],fix,lat,lon,f[7].toIntOrNull()?.takeIf{it>=0},number(f[8])?.takeIf{it>=0},if(h!=null&&geoid!=null&&f[10]=="M"&&f[12]=="M")(h+geoid).takeIf{it.isFinite()} else null,number(f[13])?.takeIf{it>=0},line)
    }
    fun gst(line:String):Gst? {
        val f=fields(line)?:return null
        if(f.size<9 || !f[0].matches(Regex("[A-Z]{2}GST")) || !validUtc(f[1]))return null
        val lat=number(f[6])?.takeIf{it>=0};val lon=number(f[7])?.takeIf{it>=0}
        return Gst(f[1],if(lat!=null&&lon!=null)hypot(lat,lon).takeIf{it.isFinite()} else null,number(f[8])?.takeIf{it>=0})
    }
    fun position(g:Gga,gst:Gst?,receivedMillis:Long):PositionStatus {
        if(g.fix==FixState.NO_FIX||g.lat==null||g.lon==null)return PositionStatus(source="Receiver")
        val u=runCatching{Utm.project(g.lat,g.lon)}.getOrNull()
        val accuracy=gst?.takeIf{sameEpoch(it.utc,g.utc)}
        return PositionStatus(fix=g.fix,easting=u?.easting,northing=u?.northing,elevation=g.height,horizontalAccuracy=accuracy?.horizontal,satellites=g.satellites,latitude=g.lat,longitude=g.lon,verticalAccuracy=accuracy?.vertical,crs=u?.let{"EPSG:"+it.epsg},timestampMillis=receivedMillis,source="Receiver",accuracyKind="GST horizontal combined standard deviation",hdop=g.hdop,correctionAge=g.correctionAge)
    }
}
