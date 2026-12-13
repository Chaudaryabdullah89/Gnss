package com.surveyx.gnss.v3.core
import kotlin.math.hypot

data class SurveyPoint(val key:String,val name:String,val code:String,val e:Double,val n:Double,val height:Double?,val accuracy:Double?,val crs:String,val time:Long,val samples:Int,val deleted:Boolean=false,val source:String="Phone",val fix:String="PHONE",val accuracyKind:String="Android estimated horizontal accuracy")
data class LocalProject(val key:String,val name:String,val description:String="",val crs:String?=null,val points:List<SurveyPoint> = emptyList())
data class LocalSurvey(val projects:List<LocalProject> = emptyList(),val activeKey:String?=null) {
    val active get()=projects.firstOrNull{it.key==activeKey}
}
object CollectionRules {
    fun validate(p:PositionStatus,crs:String?,limit:Double,now:Long) {
        require(limit.isFinite() && limit>0){"Accuracy limit must be positive"}
        require(p.fix in listOf(FixState.PHONE,FixState.SINGLE,FixState.DGNSS,FixState.FLOAT,FixState.FIXED)){"A fresh GNSS position is required"}
        require(p.timestampMillis?.let{now-it in 0..10000}==true){"Position is stale"}
        require(p.easting?.let{it.isFinite()&&it in 0.0..1000000.0}==true && p.northing?.let{it.isFinite()&&it in 0.0..10000000.0}==true && p.crs?.let{Interchange.validCrs(it)}==true){"UTM coordinates unavailable"}
        require(crs==null || p.crs==crs){"Coordinate zone differs from project; create another project"}
        require(p.horizontalAccuracy?.let{it.isFinite() && it>=0 && it<=limit}==true){"Horizontal accuracy exceeds limit or is unknown"}
    }
    /**
     * [p] on the project's grid. A position just over a UTM zone boundary is given in its own
     * zone; when the project already has a zone, it is projected again into that one from its
     * latitude and longitude, instead of being refused as "zone differs". Left as it is when that
     * isn't possible (no project zone, no latitude and longitude, or too far from the zone).
     */
    fun inProjectZone(p:PositionStatus,crs:String?):PositionStatus {
        if(crs==null || p.crs==null || p.crs==crs || !Interchange.validCrs(crs)) return p
        val lat=p.latitude ?: return p
        val lon=p.longitude ?: return p
        val epsg=crs.substringAfter(':').toInt()
        val u=runCatching{Utm.project(lat,lon,epsg%100,epsg/100==326)}.getOrNull() ?: return p
        return p.copy(easting=u.easting,northing=u.northing,crs="EPSG:"+u.epsg)
    }
    fun average(values:List<PositionStatus>):PositionStatus {
        require(values.isNotEmpty())
        val first=values.first()
        require(first.crs!=null && values.all{it.crs==first.crs && it.fix==first.fix && it.source==first.source && it.accuracyKind==first.accuracyKind})
        require(values.all{it.timestampMillis!=null && it.easting?.isFinite()==true && it.northing?.isFinite()==true && it.horizontalAccuracy?.let{a->a.isFinite() && a>=0}==true})
        require(values.map{it.timestampMillis}.distinct().size==values.size){"Duplicate observations"}
        val height=if(values.all{it.elevation?.isFinite()==true}) values.map{it.elevation!!}.average() else null
        return values.last().copy(easting=values.map{it.easting!!}.average(),northing=values.map{it.northing!!}.average(),elevation=height,horizontalAccuracy=values.maxOf{it.horizontalAccuracy!!},latitude=null,longitude=null,verticalAccuracy=null)
    }
    fun distance(a:SurveyPoint,b:PositionStatus):Double {
        require(a.crs==b.crs)
        return hypot(a.e-b.easting!!,a.n-b.northing!!)
    }
    fun nextName(project:LocalProject,prefix:String):String {
        require(prefix.isNotBlank() && prefix.length<=30)
        val taken=project.points.map{it.name.lowercase(java.util.Locale.ROOT)}.toHashSet()
        var i=1
        while((prefix+i.toString().padStart(3,'0')).lowercase(java.util.Locale.ROOT) in taken) i++
        return prefix+i.toString().padStart(3,'0')
    }
}
