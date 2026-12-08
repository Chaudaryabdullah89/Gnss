package com.surveyx.gnss.v3.ui
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import kotlin.math.*
import java.util.Locale

@Composable internal fun LiveGnssPanel(state:PhoneGnssState, sky:Boolean,start:()->Unit,stop:()->Unit) {
    val p=state.position
    FieldPanel {
        FixIndicator(p.fix)
        Text(state.message)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick=start,enabled=!state.running,modifier=Modifier.weight(1f)) {Text("Start GNSS")}
            OutlinedButton(onClick=stop,enabled=state.running,modifier=Modifier.weight(1f)) {Text("Stop")}
        }
        Text("Source: "+p.source+" • receiver fix must be verified",style=MaterialTheme.typography.labelMedium)
    }
    if(!sky) FieldPanel {
        Text(p.crs ?: "UTM unavailable")
        FieldMetric("Easting",p.easting,Modifier.fillMaxWidth())
        FieldMetric("Northing",p.northing,Modifier.fillMaxWidth())
        FieldMetric("Ellipsoidal height",p.elevation,Modifier.fillMaxWidth())
        FieldMetric("Horizontal accuracy",p.horizontalAccuracy,Modifier.fillMaxWidth())
        FieldMetric("Vertical accuracy",p.verticalAccuracy,Modifier.fillMaxWidth())
        Text("Latitude: "+(p.latitude?.let{String.format(Locale.ROOT,"%.7f",it)}?:"—"))
        Text("Longitude: "+(p.longitude?.let{String.format(Locale.ROOT,"%.7f",it)}?:"—"))
        Text("Satellites used: "+(p.satellites?.toString()?:"—"))
        Text("HDOP: "+(p.hdop?.toString()?:"—")+" / Correction age (s): "+(p.correctionAge?.toString()?:"—"))
        Text(p.accuracyKind)
        Text("UTM zone is automatic; do not mix zones in a survey. Height is not a benchmark reduced level.")
    } else FieldPanel {
        if(!state.satelliteStatusAvailable) EmptyPlot("No satellite observations",true)
        else {
            val line=MaterialTheme.colorScheme.outline
            val used=MaterialTheme.colorScheme.secondary
            val unused=MaterialTheme.colorScheme.primary
            Text("North up • elevation rings 0°, 30°, 60°")
            Canvas(Modifier.fillMaxWidth().height(240.dp).padding(12.dp)) {
                val r=size.minDimension*.46f
                for(i in 1..3) drawCircle(line,r*i/3,style=Stroke(1.dp.toPx()))
                drawLine(line,Offset(center.x,center.y-r),Offset(center.x,center.y+r))
                drawLine(line,Offset(center.x-r,center.y),Offset(center.x+r,center.y))
                state.satellites.filter{it.azimuth.isFinite() && it.elevation.isFinite() && it.elevation in 0f..90f}.forEach { sat ->
                    val a=Math.toRadians(sat.azimuth.toDouble())
                    val d=r*(90-sat.elevation)/90
                    drawCircle(if(sat.used) used else unused,5.dp.toPx(),Offset(center.x+d*sin(a).toFloat(),center.y-d*cos(a).toFloat()))
                }
            }
            Text("Used: "+state.satellites.count{it.used}+" / Visible: "+state.satellites.size)
            state.satellites.sortedWith(compareBy<Satellite>{it.constellation}.thenBy{it.id}).forEach { sat ->
                Text("${sat.constellation} ${sat.id} • ${String.format(Locale.ROOT,"%.1f",sat.cn0)} dB-Hz • "+if(sat.used) "Used" else "Not used")
            }
        }
        Text("Satellite skyplot requires phone GNSS; external receiver skyplot is not implemented.")
    }
}
