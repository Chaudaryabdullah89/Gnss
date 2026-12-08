package com.surveyx.gnss.v3.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SurveyShell(appearance: Appearance, position: PositionStatus, onAppearance: (Appearance) -> Unit) {
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var settings by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        BrandMark()
                        Column {
                            Text("SURVEYX",style=MaterialTheme.typography.titleLarge)
                            Text("GNSS PRO • ALPHA 1",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                actions = { TextButton(onClick={settings=true}) { Text("Settings") } },
                colors=TopAppBarDefaults.topAppBarColors(containerColor=MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            NavigationBar(containerColor=MaterialTheme.colorScheme.surface) {
                Destination.entries.forEach { tab ->
                    NavigationBarItem(
                        selected=destination==tab,
                        onClick={destination=tab},
                        icon={NavGlyph(tab)},
                        label={Text(tab.label,maxLines=1)},
                        modifier=Modifier.testTag("tab-"+tab.name)
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner),contentAlignment=Alignment.TopCenter) {
            Column(Modifier.widthIn(max=760.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                when(destination) {
                    Destination.HOME -> Dashboard(position) { destination=it }
                    Destination.MAP -> FeaturePage("Survey map","Spatial workspace","Coordinate plot and MapLibre basemaps will be connected in Phase 6.",listOf("Offline map regions","Survey geometry and layers","Live position and point selection"))
                    Destination.SURVEY -> FeaturePage("Field survey","Observation workspace","The observation engine is not connected in this foundation build.",listOf("Point collection","Continuous recording","Receiver connection and RTK quality"))
                    Destination.TOOLS -> FeaturePage("Engineering tools","COGO workspace","Engineering calculations will be added and validated in later phases.",listOf("Distance and bearing","Polygon area","Stakeout and traverse"))
                    Destination.PROJECTS -> FeaturePage("Projects","Project workspace","No project database is connected yet. Room persistence is planned for Phase 3.",listOf("Create and manage projects","Coordinate reference systems","Import, export and recovery"))
                }
            }
        }
    }
    if(settings) {
        AlertDialog(onDismissRequest={settings=false},title={Text("Appearance")},
            text={
                Column {
                    Text("Choose the display mode for your field environment.")
                    Appearance.entries.forEach { mode ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            RadioButton(selected=mode==appearance,onClick={onAppearance(mode)})
                            TextButton(onClick={onAppearance(mode)}) { Text(mode.label) }
                        }
                    }
                    Text("SurveyX "+BuildStage.label,style=MaterialTheme.typography.labelMedium)
                }
            },confirmButton={TextButton(onClick={settings=false}) {Text("Done")}})
    }
}
@Composable private fun BrandMark() {
    val color=MaterialTheme.colorScheme.primary
    Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer) {
        Canvas(Modifier.size(44.dp).padding(9.dp)) {
            val r=size.minDimension*.34f
            drawCircle(color,r,style=Stroke(2.dp.toPx()))
            drawCircle(color,2.dp.toPx())
            drawLine(color,Offset(center.x,0f),Offset(center.x,center.y-r*.55f),2.dp.toPx())
            drawLine(color,Offset(center.x,center.y+r*.55f),Offset(center.x,size.height),2.dp.toPx())
            drawLine(color,Offset(0f,center.y),Offset(center.x-r*.55f,center.y),2.dp.toPx())
            drawLine(color,Offset(center.x+r*.55f,center.y),Offset(size.width,center.y),2.dp.toPx())
        }
    }
}
@Composable private fun NavGlyph(tab: Destination) {
    val color=LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val w=size.width; val h=size.height; val sw=2.dp.toPx()
        fun line(a:Float,b:Float,c:Float,d:Float)=drawLine(color,Offset(w*a,h*b),Offset(w*c,h*d),sw)
        when(tab) {
            Destination.HOME -> {
                line(.1f,.45f,.5f,.1f);line(.5f,.1f,.9f,.45f);line(.23f,.36f,.23f,.9f);line(.77f,.36f,.77f,.9f);line(.23f,.9f,.77f,.9f);line(.44f,.9f,.44f,.65f);line(.56f,.9f,.56f,.65f)
            }
            Destination.MAP -> {
                line(.12f,.25f,.37f,.13f);line(.37f,.13f,.65f,.25f);line(.65f,.25f,.88f,.13f);line(.88f,.13f,.88f,.76f);line(.88f,.76f,.65f,.9f);line(.65f,.9f,.37f,.76f);line(.37f,.76f,.12f,.9f);line(.12f,.9f,.12f,.25f);line(.37f,.13f,.37f,.76f);line(.65f,.25f,.65f,.9f)
            }
            Destination.SURVEY -> {drawCircle(color,w*.32f,style=Stroke(sw));line(.5f,.04f,.5f,.35f);line(.5f,.65f,.5f,.96f);line(.04f,.5f,.35f,.5f);line(.65f,.5f,.96f,.5f)}
            Destination.TOOLS -> {drawRect(color,Offset(w*.12f,h*.29f),Size(w*.76f,h*.42f),style=Stroke(sw));for(i in 1..4){val x=.12f+i*.15f;line(x,.29f,x,if(i%2==0).52f else .43f)}}
            Destination.PROJECTS -> {val p=Path().apply{moveTo(w*.1f,h*.8f);lineTo(w*.1f,h*.2f);lineTo(w*.43f,h*.2f);lineTo(w*.53f,h*.32f);lineTo(w*.9f,h*.32f);lineTo(w*.9f,h*.8f);close()};drawPath(p,color,style=Stroke(sw))}
        }
    }
}
@Composable private fun Dashboard(position: PositionStatus, navigate: (Destination)->Unit) {
    Text("Field dashboard",style=MaterialTheme.typography.headlineLarge)
    Text("Your workspace at a glance",color=MaterialTheme.colorScheme.onSurfaceVariant)
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("POSITION STATUS",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            AssistChip(onClick={},enabled=false,label={Text(position.fix.label)})
            Text("GNSS engine not connected",style=MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Metric("Easting",position.easting,Modifier.weight(1f))
                Metric("Northing",position.northing,Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Metric("Elevation",position.elevation,Modifier.weight(1f))
                Metric("H. accuracy",position.horizontalAccuracy,Modifier.weight(1f))
            }
            Text("Satellites: "+(position.satellites?.toString()?:"—"),color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text("Workspaces",style=MaterialTheme.typography.titleLarge)
    listOf(Destination.SURVEY to "Record and inspect observations",Destination.MAP to "Explore survey geometry",Destination.TOOLS to "Engineering calculations",Destination.PROJECTS to "Organize project data").forEach { (tab,description) ->
        OutlinedCard(onClick={navigate(tab)},modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer) {
                    Box(Modifier.padding(12.dp)){NavGlyph(tab)}
                }
                Column(Modifier.weight(1f)) {
                    Text(tab.label,style=MaterialTheme.typography.titleMedium)
                    Text(description,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›",style=MaterialTheme.typography.titleLarge)
            }
        }
    }
    Text("Engineering preview • no real measurements are available in this build.",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable private fun Metric(label:String,value:Double?,modifier:Modifier=Modifier) {
    Surface(modifier=modifier,shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(label,style=MaterialTheme.typography.labelMedium)
            Text(value?.let{String.format(java.util.Locale.ROOT,"%.3f m",it)}?:"—",style=MaterialTheme.typography.titleMedium,fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold)
        }
    }
}
@Composable private fun FeaturePage(title:String,subtitle:String,description:String,features:List<String>) {
    Text(title,style=MaterialTheme.typography.headlineLarge)
    Text(subtitle,color=MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("NOT YET CONNECTED",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
            Text(description)
        }
    }
    Text("Planned capabilities",style=MaterialTheme.typography.titleLarge)
    features.forEach { feature ->
        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(feature,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                Text("Planned",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
