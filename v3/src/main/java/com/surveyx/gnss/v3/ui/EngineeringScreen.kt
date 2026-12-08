package com.surveyx.gnss.v3.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import java.util.Locale
import kotlin.math.*
import kotlinx.coroutines.delay

private fun fmt(n:Double?)=n?.takeIf{it.isFinite()}?.let{String.format(Locale.ROOT,"%.3f",it)}?:"—"
private fun grid(p:GridPoint)="E "+fmt(p.e)+"  N "+fmt(p.n)
private fun rows(s:String,min:Int,max:Int,allowed:Set<Int>):List<List<Double>> {
    val lines=s.lineSequence().filter{it.isNotBlank()}.take(max+1).toList()
    require(lines.size in min..max){"Enter "+min+"–"+max+" rows"}
    return lines.mapIndexed{i,line->
        val tokens=line.trim().split(Regex("[,;\\s]+"))
        require(tokens.size in allowed){"Row "+(i+1)+": incorrect number of values"}
        tokens.map{it.toDoubleOrNull()?.takeIf{n->n.isFinite()}?:error("Row "+(i+1)+": invalid number")}
    }
}
private fun List<Double>.point(offset:Int=0)=GridPoint(this[offset],this[offset+1])
private fun number(s:String,label:String):Double=s.trim().toDoubleOrNull()?.takeIf{it.isFinite()}?:error("Invalid "+label)

@Composable internal fun EngineeringScreen(item:Workspace,local:CollectionUi,gnss:PhoneGnssState,startGnss:()->Unit,stopGnss:()->Unit) {
    SectionTitle(item.title,item.subtitle)
    if(item==Workspace.STAKEOUT){StakeoutScreen(local,gnss,startGnss,stopGnss);return}
    if(item==Workspace.QA){QualityScreen(local);return}
    val modes=when(item){
        Workspace.DISTANCE->listOf("Inverse","Forward")
        Workspace.INTERSECTION->listOf("Lines","Circles","Line offset")
        else->listOf("Calculate")
    }
    var mode by rememberSaveable(item.name){mutableStateOf(modes.first())}
    var input by rememberSaveable(item.name,mode){mutableStateOf("")}
    var results by remember(item.name,mode){mutableStateOf<List<String>>(emptyList())}
    var error by remember(item.name,mode){mutableStateOf<String?>(null)}
    if(modes.size>1) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        modes.forEach{m->FilterChip(selected=m==mode,onClick={mode=m},label={Text(m)})}
    }
    val instructions=when(item){
        Workspace.DISTANCE->if(mode=="Inverse")"Two rows: E,N or E,N,H (same height reference)." else "First row: E,N. Second row: distance,grid bearing (degrees)."
        Workspace.AREA->"One E,N row per perimeter vertex, in order. At least three distinct vertices."
        Workspace.TRAVERSE->"First row: start E,N. Second: known end E,N. Remaining rows: leg distance,grid bearing (degrees)."
        Workspace.INTERSECTION->when(mode){"Lines"->"Four E,N rows: two points on each infinite line.";"Circles"->"Two rows: centre E,N,radius.";else->"Three E,N rows: line start, line end, point to offset."}
        Workspace.CALIBRATION->"Each row: source E,N,target E,N. At least two distinct matched controls; use three or more to assess residuals."
        else->""
    }
    FieldPanel {
        Text(instructions)
        Text("Use one consistent projected coordinate grid in metres. Results are grid values, not ground-corrected distances.",style=MaterialTheme.typography.labelMedium)
        OutlinedTextField(input,{input=it;results=emptyList();error=null},label={Text("Coordinate input")},minLines=5,maxLines=10,modifier=Modifier.fillMaxWidth())
        if(item in listOf(Workspace.DISTANCE,Workspace.AREA,Workspace.INTERSECTION)){
            val points=SurveyMap.points(local.survey.active)
            var query by rememberSaveable{mutableStateOf("")}
            if(points.isNotEmpty()){
                Text("Insert saved project point ("+(local.survey.active?.crs?:"—")+")")
                OutlinedTextField(query,{query=it},label={Text("Find point")},singleLine=true,modifier=Modifier.fillMaxWidth())
                points.filter{it.name.contains(query,true)||it.code.contains(query,true)}.take(8).forEach{p->
                    TextButton(onClick={
                        val row=if(item==Workspace.DISTANCE&&mode=="Inverse"&&p.height!=null) "${p.e},${p.n},${p.height}" else "${p.e},${p.n}"
                        input=(input.trimEnd()+"\n"+row).trimStart();results=emptyList();error=null
                    }){Text("Insert "+p.name)}
                }
            }
        }
        Button(onClick={
            results=emptyList();error=null
            try{
                results=when(item){
                    Workspace.DISTANCE->if(mode=="Inverse"){
                        val p=rows(input,2,2,setOf(2,3));val r=Engineering.inverse(p[0].point(),p[1].point(),p[0].getOrNull(2),p[1].getOrNull(2))
                        listOf("Grid distance: "+fmt(r.distance)+" m","Grid bearing: "+fmt(r.bearing)+"°","ΔE: "+fmt(r.deltaE)+" m","ΔN: "+fmt(r.deltaN)+" m","Height difference: "+fmt(r.deltaH)+" m","Slope distance: "+fmt(r.slope)+" m")
                    }else{
                        val p=rows(input,2,2,setOf(2));listOf("Computed point",grid(Engineering.forward(p[0].point(),p[1][0],p[1][1])))
                    }
                    Workspace.AREA->{
                        val p=Engineering.polygon(rows(input,3,501,setOf(2)).map{it.point()})
                        listOf("Grid area: "+fmt(p.area)+" m²","Hectares: "+fmt(p.area/10000),"Acres: "+fmt(p.area/4046.8564224),"Perimeter: "+fmt(p.perimeter)+" m")
                    }
                    Workspace.TRAVERSE->{
                        val p=rows(input,4,502,setOf(2));val r=Engineering.bowditch(p[0].point(),p[1].point(),p.drop(2).map{TraverseLeg(it[0],it[1])})
                        listOf("Unadjusted end: "+grid(r.rawEnd),"Closure ΔE: "+fmt(r.errorE)+" m","Closure ΔN: "+fmt(r.errorN)+" m","Linear closure: "+fmt(r.closure)+" m","Traverse length: "+fmt(r.length)+" m","Relative precision: "+(r.ratio?.let{"1:"+fmt(it)}?:"Zero computed misclosure"),"Adjusted stations (review before use)") + r.adjusted.mapIndexed{i,v->"Station "+i+": "+grid(v)}
                    }
                    Workspace.INTERSECTION->when(mode){
                        "Lines"->{val p=rows(input,4,4,setOf(2));listOf("Infinite line intersection",grid(Engineering.lineIntersection(p[0].point(),p[1].point(),p[2].point(),p[3].point())))}
                        "Circles"->{val p=rows(input,2,2,setOf(3));val r=Engineering.circles(p[0].point(),p[0][2],p[1].point(),p[1][2]);if(r.isEmpty())listOf("No intersection")else r.mapIndexed{i,v->"Solution "+(i+1)+": "+grid(v)}}
                        else->{val p=rows(input,3,3,setOf(2));val r=Engineering.lineOffset(p[0].point(),p[1].point(),p[2].point());listOf("Chainage: "+fmt(r.chainage)+" m","Signed offset (right +): "+fmt(r.offsetRight)+" m","Closest segment point: "+grid(r.nearest),"Distance to segment: "+fmt(r.segmentDistance)+" m")}
                    }
                    Workspace.CALIBRATION->{
                        val p=rows(input,2,200,setOf(4));val r=Engineering.calibration(p.map{CalibrationPair(it.point(),it.point(2))})
                        listOf("Scale: "+String.format(Locale.ROOT,"%.9f",r.scale),"Rotation (CCW from east): "+fmt(r.rotationDegrees)+"°","Source origin: "+grid(r.origin),"Target origin: "+grid(r.targetOrigin),"RMS horizontal residual: "+fmt(r.rms)+" m","2D only; not applied to project coordinates. Independently check controls.") + r.residuals.mapIndexed{i,v->"Control "+(i+1)+": "+fmt(v)+" m"}
                    }
                    else->emptyList()
                }
            }catch(e:Exception){error=e.message?:"Calculation failed"}
        },enabled=input.isNotBlank(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Calculate")}
        OutlinedButton(onClick={input="";results=emptyList();error=null},modifier=Modifier.fillMaxWidth()){Text("Clear")}
    }
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    if(results.isNotEmpty())FieldPanel {
        Text("Calculation results",style=MaterialTheme.typography.titleLarge)
        results.forEach{Text(it)}
    }
}
@Composable private fun StakeoutScreen(local:CollectionUi,gnss:PhoneGnssState,start:()->Unit,stop:()->Unit) {
    val project=local.survey.active
    val p=gnss.position
    var mode by rememberSaveable{mutableStateOf("Point")}
    var e by rememberSaveable(project?.key){mutableStateOf("")}
    var n by rememberSaveable(project?.key){mutableStateOf("")}
    var h by rememberSaveable(project?.key){mutableStateOf("")}
    var e2 by rememberSaveable(project?.key){mutableStateOf("")}
    var n2 by rememberSaveable(project?.key){mutableStateOf("")}
    var tolerance by rememberSaveable{mutableStateOf("0.05")}
    var accuracy by rememberSaveable{mutableStateOf("0.10")}
    var query by rememberSaveable{mutableStateOf("")}
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){now=System.currentTimeMillis();delay(500)}}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        listOf("Point","Line").forEach{m->FilterChip(selected=mode==m,onClick={mode=m},label={Text(m)})}
    }
    FieldPanel {
        Text("Project CRS: "+(project?.crs?:"Unavailable; record a project point first"))
        Text("Live source: "+p.source+" • "+p.fix.label)
        Text(gnss.message)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Button(onClick=start,enabled=!gnss.running,modifier=Modifier.weight(1f)){Text("Start GNSS")}
            OutlinedButton(onClick=stop,enabled=gnss.running,modifier=Modifier.weight(1f)){Text("Stop")}
        }
        NumericInput(if(mode=="Point")"Target easting" else "Line start easting",e){e=it}
        NumericInput(if(mode=="Point")"Target northing" else "Line start northing",n){n=it}
        if(mode=="Line"){NumericInput("Line end easting",e2){e2=it};NumericInput("Line end northing",n2){n2=it}}
        else NumericInput("Design ellipsoidal height (optional)",h){h=it}
        NumericInput("Horizontal tolerance (m)",tolerance){tolerance=it}
        NumericInput("Max reported H. accuracy (m)",accuracy){accuracy=it}
        val saved=SurveyMap.points(project)
        if(saved.isNotEmpty()){
            OutlinedTextField(query,{query=it},label={Text("Find target point")},singleLine=true,modifier=Modifier.fillMaxWidth())
            saved.filter{it.name.contains(query,true)}.take(8).forEach{s->
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TextButton(onClick={e=s.e.toString();n=s.n.toString();h=if(s.source=="Imported")"" else s.height?.toString()?:""}){Text(s.name+" → "+if(mode=="Point")"target" else "start")}
                    if(mode=="Line")TextButton(onClick={e2=s.e.toString();n2=s.n.toString()}){Text("Set end")}
                }
            }
        }
    }
    val result=runCatching {
        val crs=project?.crs ?: error("Select a project with an established CRS")
        require(gnss.running){"Start GNSS"}
        val limit=number(accuracy,"accuracy limit")
        CollectionRules.validate(p,crs,limit,now)
        val tol=number(tolerance,"tolerance");require(tol>0){"Tolerance must be positive"}
        val current=GridPoint(p.easting!!,p.northing!!)
        val target=GridPoint(number(e,"target easting"),number(n,"target northing"))
        val line=if(mode=="Line") Engineering.lineOffset(target,GridPoint(number(e2,"end easting"),number(n2,"end northing")),current) else null
        val dest=line?.nearest?:target
        val r=Engineering.inverse(current,dest,p.elevation,if(mode=="Point"&&h.isNotBlank())number(h,"design height")else null)
        Triple(r,line,tol)
    }
    result.onSuccess{(r,line,tol)->
        FieldPanel {
            Text(if(r.distance<=tol)"Within horizontal coordinate tolerance" else "Outside horizontal coordinate tolerance",style=MaterialTheme.typography.titleMedium)
            BearingDial(r.bearing)
            FieldMetric("Grid distance to target",r.distance,Modifier.fillMaxWidth())
            Text("Grid bearing: "+fmt(r.bearing)+"°")
            Text("Move east "+fmt(r.deltaE)+" m • north "+fmt(r.deltaN)+" m (signed)")
            line?.let{Text("Chainage: "+fmt(it.chainage)+" m • Right offset: "+fmt(it.offsetRight)+" m")}
            r.deltaH?.let{Text((if(it>=0)"Fill to target: "else "Cut to target: ")+fmt(abs(it))+" m (ellipsoidal height difference only)")}
            Text("Not a heading sensor or surveyed tolerance certificate. Independently verify control and accuracy. Enter design height only if its vertical reference matches the live position.")
        }
    }.onFailure{FieldPanel{Text(it.message?:"Awaiting valid input",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
}
@Composable private fun NumericInput(label:String,value:String,change:(String)->Unit){
    OutlinedTextField(value,change,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth())
}
@Composable private fun BearingDial(bearing:Double?){
    val line=MaterialTheme.colorScheme.outline;val arrow=MaterialTheme.colorScheme.primary
    Text("Grid north ↑",style=MaterialTheme.typography.labelMedium)
    Canvas(Modifier.fillMaxWidth().height(160.dp)){
        val r=size.minDimension*.43f
        drawCircle(line,r,style=Stroke(1.dp.toPx()));drawCircle(line,r*.65f,style=Stroke(1.dp.toPx()))
        drawLine(line,Offset(center.x,center.y-r),Offset(center.x,center.y+r))
        drawLine(line,Offset(center.x-r,center.y),Offset(center.x+r,center.y))
        if(bearing!=null){
            val a=Math.toRadians(bearing);val x=sin(a).toFloat();val y=-cos(a).toFloat()
            val tip=Offset(center.x+x*r*.85f,center.y+y*r*.85f)
            val base=Offset(center.x-x*r*.3f,center.y-y*r*.3f)
            val path=Path().apply{moveTo(tip.x,tip.y);lineTo(base.x-y*r*.2f,base.y+x*r*.2f);lineTo(center.x,center.y);lineTo(base.x+y*r*.2f,base.y-x*r*.2f);close()}
            drawPath(path,arrow)
        }
    }
}
@Composable private fun QualityScreen(local:CollectionUi){
    var tolerance by rememberSaveable{mutableStateOf("0.10")}
    val points=local.survey.active?.points?.filter{!it.deleted}?:emptyList()
    val limit=tolerance.toDoubleOrNull()?.takeIf{it.isFinite()&&it>0}
    FieldPanel {
        Text(local.survey.active?.name?:"No active project")
        NumericInput("Reported horizontal accuracy limit (m)",tolerance){tolerance=it}
        Text("Phone accuracy and receiver GST uncertainty are different statistics; counts are grouped by source and accuracy type. No vertical or independent field validation is claimed.")
        if(limit!=null){
            points.groupBy{it.source+" / "+it.accuracyKind}.forEach{(kind,group)->
                Text(kind,style=MaterialTheme.typography.titleMedium)
                Text("Within limit: "+group.count{it.accuracy?.let{a->a.isFinite()&&a>=0&&a<=limit}==true}+" / "+group.size)
            }
            Text("Unknown accuracy: "+points.count{it.accuracy==null})
            Text("Points above limit: "+points.count{it.accuracy?.let{a->!a.isFinite()||a<0||a>limit}==true})
            points.filter{it.accuracy?.let{a->!a.isFinite()||a<0||a>limit}==true}.take(20).forEach{Text(it.name+" • "+fmt(it.accuracy)+" m")}
        }else Text("Enter a positive finite limit",color=MaterialTheme.colorScheme.error)
    }
}
