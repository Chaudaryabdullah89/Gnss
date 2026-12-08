package com.surveyx.gnss.v3.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import java.util.Locale
import kotlin.math.*

@Composable internal fun OfflineMapScreen(local:CollectionUi,position:PositionStatus,open:(Workspace)->Unit) {
    val project=local.survey.active
    SectionTitle("Survey map","Offline coordinate workspace")
    if(project==null) {
        FieldPanel {
            Text("No active project",style=MaterialTheme.typography.titleLarge)
            Text("Create or select a project, then collect points to display its survey grid.")
            Button(onClick={open(Workspace.NEW_PROJECT)},modifier=Modifier.fillMaxWidth()){Text("Create project")}
        }
        return
    }
    key(project.key) {
        ProjectPlot(project,position)
    }
    OutlinedButton(onClick={open(Workspace.CAD)},modifier=Modifier.fillMaxWidth()){Text("Open CAD viewer")}
}
@Composable private fun ProjectPlot(project:LocalProject,position:PositionStatus) {
    val points=remember(project){SurveyMap.points(project)}
    val live=SurveyMap.live(project,position)
    var sizePx by remember{mutableStateOf(IntSize.Zero)}
    var viewport by remember(project.key){mutableStateOf<MapViewport?>(null)}
    var selectedKey by rememberSaveable(project.key){mutableStateOf<String?>(null)}
    var grid by rememberSaveable{mutableStateOf(true)}
    var labels by rememberSaveable{mutableStateOf(true)}
    var markers by rememberSaveable{mutableStateOf(true)}
    var liveLayer by rememberSaveable{mutableStateOf(true)}
    var boundaryLayer by rememberSaveable{mutableStateOf(true)}
    var boundaryKeys by rememberSaveable(project.key){mutableStateOf(arrayListOf<String>())}
    var closed by rememberSaveable(project.key){mutableStateOf(false)}
    var search by rememberSaveable(project.key){mutableStateOf("")}
    val selected=points.firstOrNull{it.key==selectedKey}
    val boundary=boundaryKeys.mapNotNull{k->points.firstOrNull{it.key==k}}
    val width=sizePx.width.toDouble();val height=sizePx.height.toDouble()
    val density=LocalDensity.current
    val tapRadius=with(density){24.dp.toPx().toDouble()}
    val labelSize=with(density){11.dp.toPx()}
    fun fit(){if(width>0 && height>0)viewport=MapViewport.fit(points.map{GridPoint(it.e,it.n)}+listOfNotNull(live),width,height)}
    LaunchedEffect(sizePx,project.crs,points.isEmpty()) {if(sizePx.width>0 && sizePx.height>0)fit()}
    val current=viewport ?: MapViewport(GridPoint(0.0,0.0),1.0)
    val step=MapViewport.gridStep(current.pixelsPerMetre)
    val colors=MaterialTheme.colorScheme
    FieldPanel {
        Text(project.name,style=MaterialTheme.typography.titleLarge)
        Text((project.crs?:"CRS pending first observation")+" • "+points.size+" plotted points")
        if(project.crs==null) Text("Record the first point to establish the project coordinate zone.")
        Text("North-up UTM grid • no imagery or internet required",style=MaterialTheme.typography.labelMedium)
        Surface(shape=RoundedCornerShape(16.dp),color=colors.surfaceVariant) {
            Box(Modifier.fillMaxWidth().height(360.dp)) {
                Canvas(Modifier.fillMaxSize().onSizeChanged{sizePx=it}
                    .semantics{contentDescription="Offline survey plot; use point search or zoom buttons for accessible navigation"}
                    .pointerInput(project.key,sizePx){
                        detectTransformGestures { centroid,pan,zoom,_ ->
                            viewport=(viewport?:current).transform(MapPixel(centroid.x.toDouble(),centroid.y.toDouble()),pan.x.toDouble(),pan.y.toDouble(),zoom.toDouble(),size.width.toDouble(),size.height.toDouble())
                        }
                    }.pointerInput(points,markers,sizePx){
                        detectTapGestures { tap ->
                            if(markers) selectedKey=SurveyMap.nearest(points,viewport?:current,MapPixel(tap.x.toDouble(),tap.y.toDouble()),size.width.toDouble(),size.height.toDouble(),tapRadius)?.key
                        }
                    }) {
                    val v=current
                    fun pixel(e:Double,n:Double):Offset {val p=v.toPixel(GridPoint(e,n),size.width.toDouble(),size.height.toDouble());return Offset(p.x.toFloat(),p.y.toFloat())}
                    if(grid){
                        val low=v.toGrid(MapPixel(0.0,size.height.toDouble()),size.width.toDouble(),size.height.toDouble())
                        val high=v.toGrid(MapPixel(size.width.toDouble(),0.0),size.width.toDouble(),size.height.toDouble())
                        var e=floor(low.e/step)*step
                        var n=floor(low.n/step)*step
                        repeat(300){if(e<=high.e){val x=pixel(e,v.center.n).x;drawLine(colors.outline.copy(alpha=.28f),Offset(x,0f),Offset(x,size.height));e+=step}}
                        repeat(300){if(n<=high.n){val y=pixel(v.center.e,n).y;drawLine(colors.outline.copy(alpha=.28f),Offset(0f,y),Offset(size.width,y));n+=step}}
                    }
                    if(boundaryLayer && boundary.size>=2){
                        val path=Path().apply {
                            val start=pixel(boundary.first().e,boundary.first().n);moveTo(start.x,start.y)
                            boundary.drop(1).forEach{val p=pixel(it.e,it.n);lineTo(p.x,p.y)}
                            if(closed && boundary.size>=3 && boundary.size==boundaryKeys.size)close()
                        }
                        if(closed && boundary.size>=3 && boundary.size==boundaryKeys.size)drawPath(path,colors.primary.copy(alpha=.15f))
                        drawPath(path,colors.primary,style=Stroke(2.dp.toPx()))
                    }
                    val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        textSize=labelSize
                        color=android.graphics.Color.argb(255,(colors.onSurfaceVariant.red*255).toInt(),(colors.onSurfaceVariant.green*255).toInt(),(colors.onSurfaceVariant.blue*255).toInt())
                    }
                    if(markers)points.forEach{p->
                        val at=pixel(p.e,p.n)
                        if(at.x in -20f..size.width+20f && at.y in -20f..size.height+20f){
                            drawCircle(if(p.key==selectedKey)colors.primary else colors.onSurfaceVariant,if(p.key==selectedKey)6.dp.toPx() else 3.5.dp.toPx(),at)
                            if(labels)drawContext.canvas.nativeCanvas.drawText(p.name,at.x+7.dp.toPx(),at.y-6.dp.toPx(),paint)
                        }
                    }
                    if(liveLayer && live!=null){
                        val p=pixel(live.e,live.n)
                        val radius=position.horizontalAccuracy?.takeIf{it.isFinite() && it>=0}?.times(v.pixelsPerMetre)?.toFloat()
                        if(radius!=null && radius.isFinite())drawCircle(colors.secondary.copy(alpha=.13f),radius,p)
                        drawCircle(colors.secondary,6.dp.toPx(),p)
                        drawCircle(colors.onSurface,8.dp.toPx(),p,style=Stroke(1.5.dp.toPx()))
                    }
                }
                Surface(Modifier.align(Alignment.TopEnd).padding(8.dp),shape=RoundedCornerShape(8.dp),color=colors.surface) {Text("N ↑",Modifier.padding(8.dp))}
                Surface(Modifier.align(Alignment.BottomStart).padding(8.dp),shape=RoundedCornerShape(8.dp),color=colors.surface){
                    Text("Grid "+String.format(Locale.ROOT,"%.4g",step)+" m",Modifier.padding(8.dp))
                }
                if(points.isEmpty() && live==null) Surface(Modifier.align(Alignment.Center),shape=RoundedCornerShape(8.dp),color=colors.surface){Text("No coordinates to plot",Modifier.padding(12.dp))}
            }
        }
        Text(String.format(Locale.ROOT,"Centre E %.2f / N %.2f",current.center.e,current.center.n),style=MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(onClick={viewport=current.transform(MapPixel(width/2,height/2),0.0,0.0,2.0,width,height)},modifier=Modifier.weight(1f)){Text("Zoom +")}
            OutlinedButton(onClick={viewport=current.transform(MapPixel(width/2,height/2),0.0,0.0,.5,width,height)},modifier=Modifier.weight(1f)){Text("Zoom −")}
            OutlinedButton(onClick={fit()},modifier=Modifier.weight(1f)){Text("Fit")}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
            listOf("←" to (60.0 to 0.0),"↑" to (0.0 to 60.0),"↓" to (0.0 to -60.0),"→" to (-60.0 to 0.0)).forEach{(label,delta)->
                OutlinedButton(onClick={viewport=current.transform(MapPixel(width/2,height/2),delta.first,delta.second,1.0,width,height)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)){Text(label)}
            }
        }
        Button(onClick={live?.let{viewport=MapViewport(it,current.pixelsPerMetre)}},enabled=live!=null,modifier=Modifier.fillMaxWidth()){Text("Centre live position")}
        if(position.fix!=FixState.NO_FIX && live==null)Text("Live fix is outside the project CRS or unavailable; not plotted.")
    }
    FieldPanel {
        Text("Map layers",style=MaterialTheme.typography.titleLarge)
        LayerSwitch("Coordinate grid",grid){grid=it}
        LayerSwitch("Survey points",markers){markers=it}
        LayerSwitch("Point labels",labels){labels=it}
        LayerSwitch("Live location / accuracy",liveLayer){liveLayer=it}
        LayerSwitch("Boundary preview",boundaryLayer){boundaryLayer=it}
    }
    FieldPanel {
        Text("Point selection",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(search,{search=it},label={Text("Find point ID or feature code")},singleLine=true,modifier=Modifier.fillMaxWidth())
        val matching=points.filter{it.name.contains(search,true)||it.code.contains(search,true)}
        if(matching.size>12)Text("Showing first 12 of "+matching.size+" matches; search to narrow.")
        matching.take(12).forEach{p->
            OutlinedButton(onClick={selectedKey=p.key;viewport=MapViewport(GridPoint(p.e,p.n),current.pixelsPerMetre)},modifier=Modifier.fillMaxWidth()){Text(p.name+"  "+p.code)}
        }
        selected?.let{p->
            Text(p.name,style=MaterialTheme.typography.titleLarge)
            Text(String.format(Locale.ROOT,"E %.3f m / N %.3f m",p.e,p.n))
            Text("Height "+(p.height?.let{String.format(Locale.ROOT,"%.3f m",it)}?:"—")+" • "+p.crs)
            Text("Reported H. accuracy "+(p.accuracy?.let{String.format(Locale.ROOT,"%.2f m",it)}?:"Unknown"))
            Button(onClick={boundaryKeys=ArrayList(boundaryKeys+p.key)},enabled=p.key !in boundaryKeys && !closed,modifier=Modifier.fillMaxWidth()){Text("Add to boundary")}
        }
    }
    FieldPanel {
        Text("Boundary sketch",style=MaterialTheme.typography.titleLarge)
        Text("Select points in perimeter order. This is a temporary visual sketch, not a validated legal boundary.")
        Text(if(boundary.isEmpty())"No vertices" else boundary.joinToString(" → "){it.name})
        if(boundary.size!=boundaryKeys.size)Text("Some vertices were removed from the project. Clear and redraw.")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(onClick={boundaryKeys=ArrayList(boundaryKeys.dropLast(1));closed=false},enabled=boundaryKeys.isNotEmpty(),modifier=Modifier.weight(1f)){Text("Undo")}
            OutlinedButton(onClick={boundaryKeys=arrayListOf();closed=false},enabled=boundaryKeys.isNotEmpty(),modifier=Modifier.weight(1f)){Text("Clear")}
        }
        Button(onClick={closed=!closed},enabled=boundary.size>=3 && boundary.size==boundaryKeys.size,modifier=Modifier.fillMaxWidth()){Text(if(closed)"Open boundary" else "Close boundary")}
    }
}
@Composable private fun LayerSwitch(label:String,checked:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(checked=checked,onCheckedChange=change)}
}
