package com.surveyx.gnss.v3.data
import com.surveyx.gnss.v3.core.*
import org.json.JSONArray
import org.json.JSONObject
object SpatialExport {
    fun geojson(project:LocalProject):String {
        val features=JSONArray()
        project.points.filter{!it.deleted}.forEach{p->
            val g=UtmInverse.convert(p.e,p.n,p.crs)
            val coords=JSONArray().put(g.longitude).put(g.latitude)
            features.put(JSONObject().put("type","Feature").put("geometry",JSONObject().put("type","Point").put("coordinates",coords)).put("properties",JSONObject().put("id",p.name).put("code",p.code).put("grid_crs",p.crs).put("easting",p.e).put("northing",p.n).put("source_height_m",p.height?:JSONObject.NULL).put("source",p.source).put("fix",p.fix)))
        }
        return JSONObject().put("type","FeatureCollection").put("features",features).toString()
    }
    private fun xml(s:String)=s.filter{it=='\n'||it=='\r'||it=='\t'||it.code>=32}.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;")
    fun kml(project:LocalProject):String=buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?><kml xmlns=\"http://www.opengis.net/kml/2.2\"><Document><name>"+xml(project.name)+"</name>")
        project.points.filter{!it.deleted}.forEach{p->
            val g=UtmInverse.convert(p.e,p.n,p.crs)
            append("<Placemark><name>"+xml(p.name)+"</name><description>"+xml(p.code+"; "+p.crs+"; source height: "+(p.height?:"unknown"))+"</description><Point><altitudeMode>clampToGround</altitudeMode><coordinates>"+g.longitude+","+g.latitude+"</coordinates></Point></Placemark>")
        }
        append("</Document></kml>")
    }
}
