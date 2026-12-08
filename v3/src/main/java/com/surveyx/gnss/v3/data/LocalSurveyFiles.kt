package com.surveyx.gnss.v3.data
import android.content.Context
import android.util.AtomicFile
import com.surveyx.gnss.v3.core.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SurveyJson {
    fun decode(text:String):LocalSurvey {
        val root=JSONObject(text)
        require(root.getInt("version")==1){"Unsupported project file version"}
        val projects=root.getJSONArray("projects").objects().map { p ->
            LocalProject(p.getString("key"),p.getString("name"),p.getString("description"),p.nullString("crs"),
                p.getJSONArray("points").objects().map { x ->
                    SurveyPoint(x.getString("key"),x.getString("name"),x.getString("code"),x.getDouble("e"),x.getDouble("n"),
                        if(x.isNull("height")) null else x.getDouble("height"),if(x.isNull("accuracy")) null else x.getDouble("accuracy"),x.getString("crs"),x.getLong("time"),x.getInt("samples"),x.getBoolean("deleted"),x.optString("source","Phone"),x.optString("fix","PHONE"),x.optString("accuracyKind","Android estimated horizontal accuracy"))
                })
        }
        return LocalSurvey(projects,root.nullString("active")).also{Interchange.validate(it)}
    }
    fun encode(value:LocalSurvey):String {
        val projects=JSONArray()
        value.projects.forEach { p ->
            val points=JSONArray()
            p.points.forEach { x -> points.put(JSONObject().put("key",x.key).put("name",x.name).put("code",x.code).put("e",x.e).put("n",x.n).put("height",x.height?:JSONObject.NULL).put("accuracy",x.accuracy?:JSONObject.NULL).put("crs",x.crs).put("time",x.time).put("samples",x.samples).put("deleted",x.deleted).put("source",x.source).put("fix",x.fix).put("accuracyKind",x.accuracyKind)) }
            projects.put(JSONObject().put("key",p.key).put("name",p.name).put("description",p.description).put("crs",p.crs?:JSONObject.NULL).put("points",points))
        }
        return JSONObject().put("version",1).put("active",value.activeKey?:JSONObject.NULL).put("projects",projects).toString()
    }
    private fun JSONObject.nullString(key:String):String?=if(isNull(key)) null else getString(key)
    private fun JSONArray.objects():List<JSONObject> = (0 until length()).map{getJSONObject(it)}
}

class LocalSurveyFiles(context:Context) {
    private val file=AtomicFile(File(context.filesDir,"survey-projects-v1.json"))
    fun read():LocalSurvey {
        if(!file.baseFile.exists() && !File(file.baseFile.path+".bak").exists() && !File(file.baseFile.path+".new").exists()) return LocalSurvey()
        return SurveyJson.decode(file.readFully().toString(Charsets.UTF_8))
    }
    fun write(value:LocalSurvey) {
        val bytes=SurveyJson.encode(value).toByteArray(Charsets.UTF_8)
        val out=file.startWrite()
        try {out.write(bytes);file.finishWrite(out)} catch(e:Exception){file.failWrite(out);throw e}
    }
}
