package com.surveyx.gnss.v3.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.util.Locale
import kotlin.math.*

private fun f(v:Double)=String.format(Locale.ROOT,"%.3f",v)
private fun parseRows(text:String,min:Int,max:Int,cols:Int):List<List<Double>> {
    val lines=text.lineSequence().filter{it.isNotBlank()}.take(max+1).toList()
    require(lines.size in min..max){"Enter "+min+"–"+max+" rows"}
    return lines.mapIndexed{i,line->
        val parts=line.trim().split(Regex("[,;\\s]+"))
        require(parts.size==cols){"Row "+(i+1)+": expected "+cols+" numbers"}
        parts.map{it.toDoubleOrNull()?.takeIf{n->n.isFinite()&&abs(n)<=1e9}?:error("Invalid number in row "+(i+1))}
    }
}
private fun List<Double>.level()=LevelPoint(this[0],this[1],this[2])
private fun triangles(text:String):List<Triangle> {
    val p=parseRows(text,3,3000,3).map{it.level()}
    require(p.size%3==0){"Each triangle requires exactly 3 rows"}
    return p.chunked(3).map{Triangle(it[0],it[1],it[2])}
}
private data class CivilOutput(val lines:List<String>,val profile:List<GridPoint> = emptyList(),val segments:List<ContourSegment> = emptyList())

@Composable internal fun AdvancedCivilScreen(item:Workspace,local:CollectionUi) {
    SectionTitle(item.title,item.subtitle)
    val modes=when(item){
        Workspace.ROAD->listOf("Station","Locate","Profile")
        Workspace.EARTHWORKS->listOf("Section","End areas","TIN volume")
        else->listOf("Contours")
    }
    var mode by rememberSaveable(item.name){mutableStateOf(modes.first())}
    var input by rememberSaveable(item.name,mode){mutableStateOf("")}
    var params by rememberSaveable(item.name,mode){mutableStateOf("")}
    var output by remember(item.name,mode){mutableStateOf<CivilOutput?>(null)}
    var error by remember(item.name,mode){mutableStateOf<String?>(null)}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    if(modes.size>1) Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
        modes.forEach{m->FilterChip(selected=mode==m,enabled=!busy,onClick={mode=m},label={Text(m)})}
    }
    val description=when(item){
        Workspace.ROAD->"Ordered centreline vertices, one E,N,H row per vertex. Straight segments with linear grades; no curves or superelevation design."
        Workspace.EARTHWORKS->when(mode){
            "Section"->"Rows: offset, existing height, design height. Offsets strictly increasing. Calculates cut and fill cross-sectional areas."
            "End areas"->"Rows: chainage, cut area, fill area. Chainages strictly increasing. Average-end-area volume."
            else->"Each triangle uses 3 E,N,height-difference rows (existing minus design). Use a common, non-overlapping triangulation of both surfaces."
        }
        else->"Each triangle uses 3 E,N,H rows. Supply a valid non-overlapping triangulated surface. Segments are not joined into polylines."
    }
    FieldPanel {
        Text(description)
        Text("Use metres and a common horizontal and vertical reference. Inputs and results are temporary; verify control, triangulation and design assumptions.",style=MaterialTheme.typography.labelMedium)
        OutlinedTextField(input,{input=it;output=null;error=null},label={Text("Coordinate / section rows")},enabled=!busy,minLines=6,maxLines=12,modifier=Modifier.fillMaxWidth())
        if(item==Workspace.ROAD||item==Workspace.CONTOURS){
            val label=when(mode){
                "Station"->"Start chainage, target chainage, right offset, crossfall %"
                "Locate"->"Start chainage, query E, query N"
                "Profile"->"Start chainage, sample interval (m)"
                else->"Contour interval (m)"
            }
            OutlinedTextField(params,{params=it;output=null;error=null},label={Text(label)},enabled=!busy,modifier=Modifier.fillMaxWidth())
        }
        if(item==Workspace.ROAD){
            var query by rememberSaveable{mutableStateOf("")}
            val pts=SurveyMap.points(local.survey.active).filter{it.height?.isFinite()==true}
            if(pts.isNotEmpty()){
                Text("Append elevated points in alignment order; imported heights may use a different datum.")
                OutlinedTextField(query,{query=it},label={Text("Find point")},enabled=!busy,modifier=Modifier.fillMaxWidth())
                pts.filter{it.name.contains(query,true)}.take(6).forEach{p->
                    TextButton(onClick={input=(input.trimEnd()+"\n"+p.e+","+p.n+","+p.height).trimStart();output=null;error=null},enabled=!busy){Text("Append "+p.name)}
                }
            }
        }
        Button(onClick={
            val text=input;val settings=params;val selected=mode
            busy=true;output=null;error=null
            scope.launch {
                try{
                    output=withContext(Dispatchers.Default){
                        when(item){
                            Workspace.ROAD->{
                                val columns=when(selected){"Station"->4;"Locate"->3;else->2}
                                val p=parseRows(settings,1,1,columns).single()
                                val road=RoadAlignment(parseRows(text,2,500,3).map{it.level()},p[0])
                                when(selected){
                                    "Station"->{val r=road.at(p[1],p[2],p[3]);CivilOutput(listOf("Chainage "+f(r.chainage),"E "+f(r.coordinate.e)+" m","N "+f(r.coordinate.n)+" m","Height "+f(r.coordinate.h)+" m","Grid bearing "+f(r.bearing)+"°","Segment "+r.segment))}
                                    "Locate"->{val r=road.project(GridPoint(p[1],p[2]));CivilOutput(listOf("Nearest chainage "+f(r.chainage)+" m","Signed lateral offset (right +) "+f(r.offset)+" m","Distance to alignment "+f(r.distance)+" m","Centreline height "+f(r.designHeight)+" m","Segment "+r.segment,"At bends/endpoints, verify the intended segment."))}
                                    else->{val r=road.sample(p[1]);CivilOutput(listOf("Longitudinal profile • "+r.size+" stations","Chainage / design height")+r.take(100).map{f(it.chainage)+" / "+f(it.coordinate.h)}+if(r.size>100)listOf("First 100 stations shown; chart includes all stations.")else emptyList(),r.map{GridPoint(it.chainage,it.coordinate.h)})}
                                }
                            }
                            Workspace.EARTHWORKS->{
                                val v=when(selected){
                                    "Section"->AdvancedCivil.crossSection(parseRows(text,2,500,3).map{it[0] to (it[1]-it[2])})
                                    "End areas"->AdvancedCivil.endArea(parseRows(text,2,1000,3).map{SectionArea(it[0],it[1],it[2])})
                                    else->triangles(text).fold(Earthwork(0.0,0.0)){a,t->a+AdvancedCivil.triangleVolume(t)}
                                }
                                val unit=if(selected=="Section")" m²" else " m³"
                                CivilOutput(listOf("Cut: "+f(v.cut)+unit,"Fill: "+f(v.fill)+unit,"Net cut minus fill: "+f(v.cut-v.fill)+unit,"No shrinkage, bulking or compaction factors applied."))
                            }
                            else->{
                                val interval=parseRows(settings,1,1,1).single().single()
                                val segments=AdvancedCivil.contours(triangles(text),interval)
                                CivilOutput(listOf(segments.size.toString()+" contour segments","Elevation levels: "+segments.map{it.elevation}.distinct().size,"Flat triangles omitted; no automatic triangulation or breaklines."),segments=segments)
                            }
                        }
                    }
                }catch(e:Exception){if(e is CancellationException)throw e;error=e.message?:"Calculation failed"}
                finally{busy=false}
            }
        },enabled=!busy&&input.isNotBlank(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(if(busy)"Calculating…" else "Calculate")}
        OutlinedButton(onClick={input="";params="";output=null;error=null},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Clear")}
    }
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    output?.let{o->FieldPanel {
        Text("Results",style=MaterialTheme.typography.titleLarge)
        o.lines.forEach{Text(it)}
        if(o.profile.isNotEmpty()){Text("Profile • independent horizontal and vertical scales");CivilPlot(listOf(CadShape("Profile",o.profile)),independentScale=true)}
        if(o.segments.isNotEmpty()){Text("Contour plan • north up");CivilPlot(o.segments.map{CadShape(f(it.elevation),listOf(it.a,it.b))})}
    }}
}
@Composable internal fun CivilPlot(shapes:List<CadShape>,independentScale:Boolean=false){
    val color=MaterialTheme.colorScheme.primary;val line=MaterialTheme.colorScheme.outline
    val points=remember(shapes){shapes.flatMap{it.vertices}}
    if(points.isEmpty()){EmptyPlot("No geometry");return}
    val minX=points.minOf{it.e};val maxX=points.maxOf{it.e};val minY=points.minOf{it.n};val maxY=points.maxOf{it.n}
    Canvas(Modifier.fillMaxWidth().height(260.dp).padding(10.dp)){
        val sx=(size.width-24).coerceAtLeast(1f)/(maxX-minX).coerceAtLeast(1e-6)
        val sy=(size.height-24).coerceAtLeast(1f)/(maxY-minY).coerceAtLeast(1e-6)
        val xScale=if(independentScale)sx else min(sx,sy)
        val yScale=if(independentScale)sy else min(sx,sy)
        fun pos(p:GridPoint)=Offset((size.width/2+(p.e-(minX+maxX)/2)*xScale).toFloat(),(size.height/2-(p.n-(minY+maxY)/2)*yScale).toFloat())
        drawRect(line.copy(alpha=.35f),style=Stroke(1.dp.toPx()))
        shapes.forEach{s->
            if(s.vertices.size==1)drawCircle(color,3.dp.toPx(),pos(s.vertices.first()))
            else if(s.vertices.isNotEmpty()){
                val path=Path().apply{val a=pos(s.vertices.first());moveTo(a.x,a.y);s.vertices.drop(1).forEach{p->val b=pos(p);lineTo(b.x,b.y)};if(s.closed)close()}
                drawPath(path,color,style=Stroke(1.5.dp.toPx()))
            }
        }
    }
}
