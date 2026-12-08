package com.surveyx.gnss.v3.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.FixState
import java.util.Locale

@Composable internal fun FieldPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline.copy(alpha=.35f))) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
    }
}
@Composable internal fun SectionTitle(title: String, subtitle: String) {
    Text(title,style=MaterialTheme.typography.headlineLarge)
    Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable internal fun FixIndicator(fix: FixState) {
    val colors=MaterialTheme.colorScheme
    val tone=when(fix) { FixState.FIXED -> colors.secondary; FixState.NO_FIX -> colors.error; else -> colors.primary }
    Surface(shape=RoundedCornerShape(50),color=tone.copy(alpha=.13f)) {
        Row(Modifier.padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Canvas(Modifier.size(8.dp)) { drawCircle(tone) }
            Text(fix.label,color=tone,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold)
        }
    }
}
@Composable internal fun FieldMetric(label:String,value:Double?,modifier:Modifier=Modifier) {
    Surface(modifier=modifier,shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(label,style=MaterialTheme.typography.labelMedium)
            Text(value?.takeIf { it.isFinite() }?.let { String.format(Locale.ROOT,"%.3f",it) } ?: "—",style=MaterialTheme.typography.titleLarge,fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold)
            Text("m",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable internal fun PhaseNotice(phase:Int, message:String) {
    Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text("PLANNED · PHASE "+phase,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)
            Text(message,color=MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
@Composable internal fun EmptyPlot(label:String, circular:Boolean=false) {
    val line=MaterialTheme.colorScheme.outline.copy(alpha=.45f)
    val bg=MaterialTheme.colorScheme.surfaceVariant
    val fg=MaterialTheme.colorScheme.onSurfaceVariant
    Surface(shape=RoundedCornerShape(18.dp),color=bg) {
        Box(Modifier.fillMaxWidth().height(210.dp),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                if(circular) {
                    val r=size.minDimension*.44f
                    for(i in 1..3) drawCircle(line,r*i/3,style=Stroke(1.dp.toPx()))
                    drawLine(line,Offset(center.x,center.y-r),Offset(center.x,center.y+r))
                    drawLine(line,Offset(center.x-r,center.y),Offset(center.x+r,center.y))
                } else {
                    for(i in 0..10) {
                        val x=size.width*i/10; val y=size.height*i/10
                        drawLine(line,Offset(x,0f),Offset(x,size.height));drawLine(line,Offset(0f,y),Offset(size.width,y))
                    }
                }
            }
            Surface(shape=RoundedCornerShape(8.dp),color=bg) {
                Text(label,Modifier.padding(12.dp),color=fg,style=MaterialTheme.typography.labelMedium)
            }
        }
    }
}
