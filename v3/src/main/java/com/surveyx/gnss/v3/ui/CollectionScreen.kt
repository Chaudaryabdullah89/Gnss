package com.surveyx.gnss.v3.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import java.util.Locale

@Composable internal fun CollectionScreen(item:Workspace,local:CollectionUi,gnss:PhoneGnssState,controller:CollectionController,startGnss:()->Unit,stopGnss:()->Unit) {
    SectionTitle(item.title,item.subtitle)
    Text(local.message)
    if(item==Workspace.NEW_PROJECT) {
        var name by rememberSaveable{mutableStateOf("")}
        var description by rememberSaveable{mutableStateOf("")}
        FieldPanel {
            OutlinedTextField(name,{name=it},label={Text("Project name")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(description,{description=it},label={Text("Description")},modifier=Modifier.fillMaxWidth())
            Text("WGS84 / UTM zone locks on first saved observation. Ellipsoidal heights only.")
            Button(onClick={controller.create(name,description)},enabled=local.ready && local.mode==null && name.isNotBlank(),modifier=Modifier.fillMaxWidth()) {Text("Create local project")}
        }
        return
    }
    val project=local.survey.active
    FieldPanel {
        Text(project?.name ?: "No project selected",style=MaterialTheme.typography.titleLarge)
        Text(project?.crs ?: "UTM zone will lock at first point")
        FixIndicator(gnss.position.fix)
        Text(gnss.message)
        FieldMetric("Horizontal accuracy",gnss.position.horizontalAccuracy,Modifier.fillMaxWidth())
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick=startGnss,enabled=!gnss.running,modifier=Modifier.weight(1f)){Text("Start GNSS")}
            OutlinedButton(onClick=stopGnss,enabled=gnss.running,modifier=Modifier.weight(1f)){Text("Stop GNSS")}
        }
    }
    var id by rememberSaveable{mutableStateOf("")}
    var code by rememberSaveable{mutableStateOf("")}
    var limit by rememberSaveable{mutableStateOf("10")}
    var samples by rememberSaveable{mutableStateOf("1")}
    var prefix by rememberSaveable{mutableStateOf("P")}
    var seconds by rememberSaveable{mutableStateOf("5")}
    var distance by rememberSaveable{mutableStateOf("5")}
    var distanceMode by rememberSaveable{mutableStateOf(false)}
    val available=local.ready && local.mode==null && gnss.running && project!=null
    val max=limit.toDoubleOrNull()
    val cnt=samples.toIntOrNull()
    val sec=seconds.toIntOrNull()
    val dist=distance.toDoubleOrNull()
    FieldPanel {
        Text("Observation settings",style=MaterialTheme.typography.titleLarge)
        if(item==Workspace.POINT) {
            OutlinedTextField(id,{id=it},label={Text("Point ID (blank = automatic)")},enabled=local.mode==null,modifier=Modifier.fillMaxWidth())
            NumberField("Observations to average (1–60)",samples,{samples=it},local.mode==null)
        } else {
            OutlinedTextField(prefix,{prefix=it},label={Text("Point prefix")},enabled=local.mode==null,modifier=Modifier.fillMaxWidth())
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=!distanceMode,onClick={if(local.mode==null)distanceMode=false},label={Text("Time")})
                FilterChip(selected=distanceMode,onClick={if(local.mode==null)distanceMode=true},label={Text("Distance")})
            }
            NumberField("Interval (seconds)",seconds,{seconds=it},local.mode==null)
            NumberField("Minimum distance (m)",distance,{distance=it},local.mode==null)
        }
        OutlinedTextField(code,{code=it},label={Text("Feature code")},enabled=local.mode==null,modifier=Modifier.fillMaxWidth())
        NumberField("Maximum H. accuracy (m)",limit,{limit=it},local.mode==null)
        if(item==Workspace.POINT) Button(onClick={controller.record(id,code,max!!,cnt!!)},enabled=available && max?.let{it.isFinite() && it>0}==true && cnt!=null && cnt in 1..60,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Record point")}
        else Button(onClick={controller.auto(prefix,code,max!!,sec!!,dist!!,distanceMode)},enabled=available && max?.let{it.isFinite() && it>0}==true && sec!=null && sec in 1..3600 && dist?.let{it.isFinite() && it>0}==true && prefix.isNotBlank(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Start automatic recording")}
        if(local.mode!=null) {
            Text("Captured observations: "+local.progress)
            OutlinedButton(onClick=controller::stop,modifier=Modifier.fillMaxWidth()){Text("Stop collection")}
        }
        Text("Phone or compatible receiver GNSS. Averaging does not establish survey-grade accuracy. Collection stops when the app leaves the foreground.")
    }
}
@Composable private fun NumberField(label:String,value:String,onChange:(String)->Unit,enabled:Boolean) {
    OutlinedTextField(value,onChange,label={Text(label)},enabled=enabled,singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth())
}
@Composable internal fun ProjectManager(local:CollectionUi,controller:CollectionController,newProject:()->Unit) {
    Text("On-device projects",style=MaterialTheme.typography.headlineLarge)
    Text(local.message)
    Button(onClick=newProject,enabled=local.ready && local.mode==null,modifier=Modifier.fillMaxWidth()){Text("Create project")}
    local.survey.projects.forEach {p->
        FieldPanel {
            Text(p.name,style=MaterialTheme.typography.titleLarge)
            if(p.description.isNotBlank())Text(p.description)
            Text((p.crs?:"No CRS yet")+" • "+p.points.count{!it.deleted}+" points")
            if(p.key==local.survey.activeKey) Text("Active project")
            else OutlinedButton(onClick={controller.select(p.key)},enabled=local.mode==null){Text("Select")}
        }
    }
    val project=local.survey.active ?: return
    var trash by rememberSaveable{mutableStateOf(false)}
    var query by rememberSaveable{mutableStateOf("")}
    var page by rememberSaveable(project.key,trash,query){mutableIntStateOf(0)}
    var selected by remember{mutableStateOf<SurveyPoint?>(null)}
    var deleting by remember{mutableStateOf<SurveyPoint?>(null)}
    Text("Point manager",style=MaterialTheme.typography.titleLarge)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=!trash,onClick={trash=false},label={Text("Points")})
        FilterChip(selected=trash,onClick={trash=true},label={Text("Trash")})
    }
    OutlinedTextField(query,{query=it},label={Text("Search ID or code")},modifier=Modifier.fillMaxWidth(),singleLine=true)
    val matches=project.points.filter{it.deleted==trash && (it.name.contains(query,true)||it.code.contains(query,true))}
    val lastPage=((matches.size-1).coerceAtLeast(0))/25
    val actual=page.coerceIn(0,lastPage)
    Text("Showing "+matches.size+" matching points")
    matches.drop(actual*25).take(25).forEach{p->
        FieldPanel{
            Text(p.name+"  "+p.code,style=MaterialTheme.typography.titleMedium)
            Text(String.format(Locale.ROOT,"E %.3f   N %.3f",p.e,p.n))
            Text("H "+(p.height?.let{String.format(Locale.ROOT,"%.3f m",it)}?:"—")+" • "+p.crs)
            Text("Accuracy "+(p.accuracy?.let{String.format(Locale.ROOT,"%.2f m",it)}?:"Unknown")+" • "+p.samples+" observations")
            Text(p.source+" • "+p.fix+" • "+p.accuracyKind)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                if(trash)OutlinedButton(onClick={controller.delete(p.key,false)},enabled=local.mode==null){Text("Restore")}
                else{
                    OutlinedButton(onClick={selected=p},enabled=local.mode==null){Text("Edit ID / code")}
                    TextButton(onClick={deleting=p},enabled=local.mode==null){Text("Delete")}
                }
            }
        }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedButton(onClick={page=actual-1},enabled=actual>0){Text("Previous")}
        Text((actual+1).toString()+" / "+(lastPage+1))
        OutlinedButton(onClick={page=actual+1},enabled=actual<lastPage){Text("Next")}
    }
    selected?.let{p->
        var name by remember(p.key){mutableStateOf(p.name)}
        var code by remember(p.key){mutableStateOf(p.code)}
        AlertDialog(onDismissRequest={selected=null},title={Text("Edit point details")},text={Column{
            OutlinedTextField(name,{name=it},label={Text("Point ID")})
            OutlinedTextField(code,{code=it},label={Text("Feature code")})
            Text("Observed coordinates remain unchanged.")
        }},confirmButton={TextButton(onClick={controller.edit(p.key,name,code);selected=null}){Text("Save")}},dismissButton={TextButton(onClick={selected=null}){Text("Cancel")}})
    }
    deleting?.let{p->AlertDialog(onDismissRequest={deleting=null},title={Text("Move "+p.name+" to trash?")},text={Text("You can restore it later.")},confirmButton={TextButton(onClick={controller.delete(p.key,true);deleting=null}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
