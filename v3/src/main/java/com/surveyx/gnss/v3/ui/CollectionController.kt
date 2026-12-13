package com.surveyx.gnss.v3.ui
import android.content.Context
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.data.LocalSurveyFiles
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class CollectionUi(val survey:LocalSurvey=LocalSurvey(),val ready:Boolean=false,val message:String="Opening local files",val mode:String?=null,val progress:Int=0)
class CollectionController(context:Context,private val scope:CoroutineScope,private val gnss:StateFlow<PhoneGnssState>) {
    private val files=LocalSurveyFiles(context)
    private val mutex=Mutex()
    private val mutable=MutableStateFlow(CollectionUi())
    val state=mutable.asStateFlow()
    private var job:Job?=null
    private var lastCapture:Long?=null
    init {scope.launch {
        try {val data=withContext(Dispatchers.IO){files.read()};mutable.value=CollectionUi(data,true,"Local files ready")}
        catch(e:Exception){if(e is CancellationException)throw e;message("Cannot open local file. Recording disabled to protect existing data.")}
    }}
    private fun message(s:String){mutable.value=mutable.value.copy(message=s)}
    private suspend fun change(block:(LocalSurvey)->LocalSurvey) {
        mutex.withLock {
            require(mutable.value.ready){"Local file is unavailable"}
            val next=block(mutable.value.survey)
            Interchange.validate(next)
            withContext(NonCancellable){
                withContext(Dispatchers.IO){files.write(next)}
                mutable.value=mutable.value.copy(survey=next)
            }
        }
    }
    private fun task(action:suspend ()->Unit) {scope.launch {
        try {action()} catch(e:Exception){if(e is CancellationException)throw e;message(e.message?:"Local operation failed")}
    }}
    private fun replace(s:LocalSurvey,p:LocalProject)=s.copy(projects=s.projects.map{if(it.key==p.key)p else it})
    fun importProject(p:LocalProject)=task {
        require(job?.isCompleted!=false){"Stop collection first"}
        Interchange.validate(LocalSurvey(listOf(p),p.key))
        change{it.copy(projects=it.projects+p,activeKey=p.key)}
        message("Imported "+p.points.size+" points into a new project")
    }
    fun restoreBackup(backup:LocalSurvey)=task {
        require(job?.isCompleted!=false){"Stop collection first"}
        change{Interchange.mergeCopies(it,backup)}
        message("Restored "+backup.projects.size+" project copies; existing projects retained")
    }
    fun create(name:String,description:String)=task {
        require(job?.isCompleted!=false){"Stop collection first"}
        require(name.isNotBlank() && name.length<=100){"Enter a project name (1–100 characters)"}
        val p=LocalProject(UUID.randomUUID().toString(),name.trim(),description.trim().take(500))
        change{it.copy(projects=it.projects+p,activeKey=p.key)}
        message("Project created on device")
    }
    fun select(key:String)=task {require(job?.isCompleted!=false){"Stop collection first"};change{s->require(s.projects.any{it.key==key});s.copy(activeKey=key)};message("Project selected")}
    fun edit(key:String,name:String,code:String)=task {
        require(job?.isCompleted!=false){"Stop collection first"}
        require(name.isNotBlank() && name.length<=80 && code.length<=120){"Invalid point name or code"}
        change{s->val p=requireNotNull(s.active);require(p.points.any{it.key==key}){"Point no longer exists in active project"};require(p.points.none{it.key!=key && it.name.equals(name.trim(),true)}){"Point ID already exists"};replace(s,p.copy(points=p.points.map{if(it.key==key)it.copy(name=name.trim(),code=code.trim()) else it}))}
        message("Point details updated")
    }
    fun delete(key:String,deleted:Boolean)=task {require(job?.isCompleted!=false){"Stop collection first"};change{s->val p=requireNotNull(s.active);require(p.points.any{it.key==key}){"Point no longer exists in active project"};replace(s,p.copy(points=p.points.map{if(it.key==key)it.copy(deleted=deleted)else it}))};message(if(deleted)"Point moved to trash" else "Point restored")}
    private suspend fun save(p:PositionStatus,name:String,code:String,samples:Int,limit:Double,projectKey:String):SurveyPoint {
        var result:SurveyPoint?=null
        change{s->
            val project=requireNotNull(s.active){"Create or select a project"}
            require(project.key==projectKey){"Project changed"}
            CollectionRules.validate(p,project.crs,limit,System.currentTimeMillis())
            require(p.timestampMillis!=lastCapture && project.points.none{it.time==p.timestampMillis && it.source==p.source}){"Wait for a new GNSS observation"}
            val id=name.trim().ifBlank{CollectionRules.nextName(project,"P")}
            require(id.length<=80 && code.length<=120){"Point ID or code too long"}
            require(project.points.none{it.name.equals(id,true)}){"Point ID already exists"}
            val point=SurveyPoint(UUID.randomUUID().toString(),id,code.trim(),p.easting!!,p.northing!!,p.elevation,p.horizontalAccuracy!!,p.crs!!,p.timestampMillis!!,samples,source=p.source,fix=p.fix.name,accuracyKind=p.accuracyKind)
            result=point
            replace(s,project.copy(crs=project.crs?:p.crs,points=project.points+point))
        }
        lastCapture=p.timestampMillis
        return requireNotNull(result)
    }
    private fun start(mode:String,work:suspend ()->Unit) {
        if(job?.isCompleted==false){message("Stop the current collection first");return}
        if(!mutable.value.ready || mutable.value.survey.active==null){message("Create or select a project first");return}
        if(!gnss.value.running){message("Start a GNSS source first");return}
        mutable.value=mutable.value.copy(mode=mode,progress=0)
        job=scope.launch {
            try {work()} catch(e:Exception){if(e is CancellationException)throw e;message(e.message?:"Collection failed")}
            finally {mutable.value=mutable.value.copy(mode=null,progress=0)}
        }
    }
    fun record(name:String,code:String,limit:Double,count:Int) = start("manual") {
        require(count in 1..60){"Average 1–60 observations"}
        val project=mutable.value.survey.active!!
        require(limit.isFinite() && limit>0){"Invalid accuracy threshold"}
        val values=mutableListOf<PositionStatus>()
        val deadline=android.os.SystemClock.elapsedRealtime()+count*3000L+15000
        var seen=lastCapture
        while(values.size<count){
            require(gnss.value.running){"GNSS stopped"}
            require(android.os.SystemClock.elapsedRealtime()<deadline){"Timed out waiting for quality observations"}
            val p=CollectionRules.inProjectZone(gnss.value.position,project.crs?:values.firstOrNull()?.crs)
            if(p.timestampMillis!=seen && (values.isEmpty() || (p.fix==values.first().fix && p.source==values.first().source)) && runCatching{CollectionRules.validate(p,project.crs?:values.firstOrNull()?.crs,limit,System.currentTimeMillis())}.isSuccess) {
                seen=p.timestampMillis;values.add(p);mutable.value=mutable.value.copy(progress=values.size)
            }
            if(values.size<count)delay(200)
        }
        val point=save(CollectionRules.average(values),name,code,count,limit,project.key)
        message("Saved "+point.name+" locally")
    }
    fun auto(prefix:String,code:String,limit:Double,seconds:Int,minDistance:Double,distanceMode:Boolean)=start("auto") {
        require(prefix.isNotBlank() && prefix.length<=30 && limit.isFinite() && limit>0 && seconds in 1..3600 && minDistance.isFinite() && minDistance>0){"Invalid automatic recording settings"}
        val key=mutable.value.survey.active!!.key
        var last:SurveyPoint?=null
        var next=0L
        var count=0
        while(currentCoroutineContext().isActive){
            require(gnss.value.running){"GNSS stopped"}
            val project=mutable.value.survey.active!!
            val p=CollectionRules.inProjectZone(gnss.value.position,project.crs)
            val now=android.os.SystemClock.elapsedRealtime()
            if(p.timestampMillis!=lastCapture && runCatching{CollectionRules.validate(p,project.crs,limit,System.currentTimeMillis())}.isSuccess &&
                (if(distanceMode) last?.let{CollectionRules.distance(it,p)>=minDistance}?:true else now>=next)) {
                last=save(p,CollectionRules.nextName(project,prefix.trim()),code,1,limit,key);next=now+seconds*1000L;count++
                mutable.value=mutable.value.copy(progress=count,message="Saved "+last.name)
            }
            delay(250)
        }
    }
    fun stop(){job?.cancel();message("Collection stopped")}
}
