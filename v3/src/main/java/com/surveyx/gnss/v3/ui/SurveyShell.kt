package com.surveyx.gnss.v3.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SurveyShell(
    appearance: Appearance, position: PositionStatus, onAppearance: (Appearance) -> Unit,
    showIntro: Boolean = false, onFinishIntro: () -> Unit = {},
    error: String? = null, onClearError: () -> Unit = {},
    gnss: PhoneGnssState = PhoneGnssState(), onStartGnss: () -> Unit = {}, onStopGnss: () -> Unit = {}, collection: CollectionController? = null,
    receiver: com.surveyx.gnss.v3.data.ExternalReceiver? = null, onPrepareReceiver:()->Unit = {}, onPaired:()->Unit = {}
) {
    val local = if(collection!=null) collection.state.collectAsState().value else CollectionUi()
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    var detail by rememberSaveable { mutableStateOf<Workspace?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var help by rememberSaveable { mutableStateOf(false) }
    val snackbar=remember { SnackbarHostState() }
    LaunchedEffect(error) { if(error!=null) { snackbar.showSnackbar(error);onClearError() } }
    fun navigate(tab:Destination) { destination=tab;detail=null }
    fun open(workspace:Workspace) { destination=workspace.tab;detail=workspace }
    BackHandler(enabled=detail!=null || destination!=Destination.HOME) {
        if(detail!=null) detail=null else navigate(Destination.HOME)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide=maxWidth>=720.dp
        Scaffold(
            containerColor=MaterialTheme.colorScheme.background,
            snackbarHost={SnackbarHost(snackbar)},
            topBar={
                Column {
                TopAppBar(
                    title={
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            BrandMark()
                            Column {
                                Text("SurveyX GNSS",style=MaterialTheme.typography.titleMedium,color=androidx.compose.ui.graphics.Color.White,maxLines=1)
                                Text("Pro 3.0 · by SurveyX Digital",style=MaterialTheme.typography.labelMedium,color=OnNavy,maxLines=1)
                            }
                        }
                    },
                    navigationIcon={if(detail!=null) TextButton(onClick={detail=null},colors=ButtonDefaults.textButtonColors(contentColor=Gold)) {Text("‹ Back")}},
                    actions={TextButton(onClick={settings=true},colors=ButtonDefaults.textButtonColors(contentColor=Gold)) {Text("Settings")}},
                    colors=TopAppBarDefaults.topAppBarColors(containerColor=Navy,titleContentColor=androidx.compose.ui.graphics.Color.White,navigationIconContentColor=Gold,actionIconContentColor=Gold)
                )
                if(local.mode!=null) Surface(color=Gold,contentColor=androidx.compose.ui.graphics.Color(0xFF171802)) { Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) { Text("Recording • "+local.progress,Modifier.weight(1f)); TextButton(onClick={collection?.stop()}){Text("Stop")} } }
                }
            },
            bottomBar={if(!wide) NavigationBar(containerColor=Navy,contentColor=OnNavy) {
                Destination.entries.forEach { tab ->
                    NavigationBarItem(selected=destination==tab,onClick={navigate(tab)},icon={NavGlyph(tab)},label={Text(tab.label,maxLines=1)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Gold,selectedTextColor=androidx.compose.ui.graphics.Color.White,indicatorColor=androidx.compose.ui.graphics.Color(0x29FFFFFF),unselectedIconColor=OnNavy,unselectedTextColor=OnNavy),modifier=Modifier.testTag("tab-"+tab.name))
                }
            }}
        ) { inner ->
            Row(Modifier.fillMaxSize().padding(inner)) {
                if(wide) NavigationRail(containerColor=Navy,contentColor=OnNavy) {
                    Destination.entries.forEach { tab ->
                        NavigationRailItem(selected=destination==tab,onClick={navigate(tab)},icon={NavGlyph(tab)},label={Text(tab.label)},colors=NavigationRailItemDefaults.colors(selectedIconColor=Gold,selectedTextColor=androidx.compose.ui.graphics.Color.White,indicatorColor=androidx.compose.ui.graphics.Color(0x29FFFFFF),unselectedIconColor=OnNavy,unselectedTextColor=OnNavy),modifier=Modifier.testTag("tab-"+tab.name))
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight(),contentAlignment=Alignment.TopCenter) {
                    val route=detail?.name ?: destination.name
                    Crossfade(targetState=route,label="workspace transition") { page ->
                        key(page) {
                            Column(Modifier.widthIn(max=760.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                                val workspace=Workspace.entries.firstOrNull{it.name==page}
                                if(workspace!=null) {
                                    if(collection!=null && workspace in listOf(Workspace.DATA,Workspace.REPORTS)) {
                                        DataScreen(workspace,local,collection)
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else if(workspace==Workspace.CAD) {
                                        CadScreen()
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else if(workspace in listOf(Workspace.ROAD,Workspace.EARTHWORKS,Workspace.CONTOURS)) {
                                        AdvancedCivilScreen(workspace,local)
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else if(workspace in listOf(Workspace.DISTANCE,Workspace.AREA,Workspace.TRAVERSE,Workspace.INTERSECTION,Workspace.CALIBRATION,Workspace.STAKEOUT,Workspace.QA)) {
                                        EngineeringScreen(workspace,local,gnss,onStartGnss,onStopGnss)
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else if(receiver!=null && workspace in listOf(Workspace.RECEIVER,Workspace.NTRIP,Workspace.DIAGNOSTICS)) {
                                        ReceiverScreen(workspace,receiver,onPrepareReceiver,onPaired)
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else if(workspace==Workspace.BASEMAP) {
                                        OfflineMapScreen(local,position,::open)
                                    } else if(collection!=null && workspace in listOf(Workspace.POINT,Workspace.CONTINUOUS,Workspace.NEW_PROJECT)) {
                                        CollectionScreen(workspace,local,gnss,collection,onStartGnss,onStopGnss)
                                        OutlinedButton(onClick={detail=null},modifier=Modifier.fillMaxWidth()){Text("Back to workspace")}
                                    } else WorkspaceDetail(workspace,position,gnss,onStartGnss,onStopGnss){detail=null}
                                }
                                else when(Destination.valueOf(page)) {
                                    Destination.HOME -> PremiumDashboard(position,gnss,local,::navigate,::open)
                                    Destination.MAP -> OfflineMapScreen(local,position,::open)
                                    Destination.SURVEY -> WorkspacePage(Destination.SURVEY,"Field survey","Observation workspace",::open)
                                    Destination.TOOLS -> WorkspacePage(Destination.TOOLS,"Engineering tools","COGO workspace",::open)
                                    Destination.PROJECTS -> {
                                        if(collection!=null) ProjectManager(local,collection){open(Workspace.NEW_PROJECT)}
                                        WorkspacePage(Destination.PROJECTS,"Projects","Project workspace",::open)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if(settings) AlertDialog(
        onDismissRequest={settings=false},title={Text("Appearance")},
        text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())) {
            Text("Choose a display mode for your field environment.")
            Appearance.entries.forEach { mode ->
                Row(verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=mode==appearance,onClick={onAppearance(mode)},modifier=Modifier.testTag("theme-"+mode.name))
                    TextButton(onClick={onAppearance(mode)}) {Text(mode.label)}
                }
            }
            HorizontalDivider()
            TextButton(onClick={settings=false;help=true}) {Text("About & field guide")}
            Text("SurveyX "+BuildStage.label,style=MaterialTheme.typography.labelMedium)
        }},confirmButton={TextButton(onClick={settings=false}){Text("Done")}}
    )
    if(help || showIntro) AlertDialog(
        onDismissRequest={if(help) help=false else onFinishIntro()},
        title={Text(if(help) "Field guide" else "Welcome to SurveyX")},
        text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("A native workspace for engineering surveying.")
            Text("Home • Check positioning status and open survey workspaces.")
            Text("Map • Plot and inspect saved survey points offline.")
            Text("Survey • Access observation and receiver interfaces.")
            Text("Tools & Projects • Explore engineering workflows and project setup.")
            Text("Phone GNSS can be started with precise location permission. Projects and point collection use local files. Compatible Bluetooth Classic or TCP receivers can be connected.")
        }},
        confirmButton={Button(onClick={if(help) help=false else onFinishIntro()}) {Text(if(help) "Close" else "Explore app")}}
    )
}
@Composable private fun BrandMark() {
    val color=Gold
    Surface(shape=RoundedCornerShape(12.dp),color=androidx.compose.ui.graphics.Color(0x14FFFFFF)) {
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

@Composable private fun PremiumDashboard(position:PositionStatus,gnss:PhoneGnssState,local:CollectionUi,navigate:(Destination)->Unit,open:(Workspace)->Unit) {
    SectionTitle("Field dashboard","Your surveying workspace at a glance")
    FieldPanel {
        Text("ACTIVE PROJECT",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text(local.survey.active?.name ?: "No project selected",style=MaterialTheme.typography.titleLarge)
        Text((local.survey.active?.points?.count{!it.deleted} ?: 0).toString()+" saved points")
        OutlinedButton(onClick={navigate(Destination.PROJECTS)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Open projects")}
    }
    FieldPanel {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("POSITION STATUS",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
            FixIndicator(position.fix)
        }
        Text(gnss.message,style=MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            FieldMetric("Easting",position.easting,Modifier.weight(1f))
            FieldMetric("Northing",position.northing,Modifier.weight(1f))
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            FieldMetric("Elevation",position.elevation,Modifier.weight(1f))
            FieldMetric("H. accuracy",position.horizontalAccuracy,Modifier.weight(1f))
        }
        Text("Satellites: "+(position.satellites?.toString()?:"—"),color=MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick={open(Workspace.GNSS)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Position details")}
    }
    Text("Quick workspaces",style=MaterialTheme.typography.titleLarge)
    listOf(Workspace.POINT,Workspace.STAKEOUT,Workspace.RECEIVER,Workspace.SATELLITES,Workspace.NTRIP,Workspace.NEW_PROJECT).chunked(2).forEach { pair ->
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            pair.forEach { item ->
                OutlinedCard(onClick={open(item)},modifier=Modifier.weight(1f).heightIn(min=110.dp)) {
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        NavGlyph(item.tab)
                        Text(item.title,style=MaterialTheme.typography.titleMedium)
                        Text("Open workspace",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    Text("Verify receiver-reported accuracy against known control points.",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable private fun WorkspacePage(tab:Destination,title:String,subtitle:String,open:(Workspace)->Unit) {
    var query by rememberSaveable(tab.name) {mutableStateOf("")}
    SectionTitle(title,subtitle)
    when(tab) {
        Destination.MAP -> {EmptyPlot("No map or survey data");PhaseNotice(6,"Real basemaps and survey layers are not connected yet.")}
        Destination.PROJECTS -> Text("Projects are stored in private local files. V2 projects remain separate.")
        Destination.SURVEY -> Text("Phone GNSS and compatible external receivers are supported.")
        Destination.TOOLS -> Text("Grid calculations, stakeout and control checks run locally. Verify results before field use.")
        else -> Unit
    }
    OutlinedTextField(value=query,onValueChange={query=it},label={Text("Search workspaces")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("workspace-search"))
    val matches=Workspace.forTab(tab,query)
    if(matches.isEmpty()) Text("No matching workspaces",color=MaterialTheme.colorScheme.onSurfaceVariant)
    matches.forEach { item ->
        OutlinedCard(onClick={open(item)},modifier=Modifier.fillMaxWidth().testTag("workspace-"+item.name)) {
            Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Surface(shape=RoundedCornerShape(10.dp),color=MaterialTheme.colorScheme.primaryContainer) {
                    Box(Modifier.padding(12.dp)){NavGlyph(item.tab)}
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(item.title,style=MaterialTheme.typography.titleMedium)
                    Text(item.subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if(item==Workspace.CRS) "Reference information" else "Open workspace",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                }
                Text("›",style=MaterialTheme.typography.titleLarge)
            }
        }
    }
}
@Composable private fun WorkspaceDetail(item:Workspace,position:PositionStatus,gnss:PhoneGnssState,onStartGnss:()->Unit,onStopGnss:()->Unit,onBack:()->Unit) {
    SectionTitle(item.title,item.subtitle)
    if(item==Workspace.GNSS || item==Workspace.SATELLITES) {
        LiveGnssPanel(gnss,item==Workspace.SATELLITES,onStartGnss,onStopGnss)
        OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Back to workspace")}
        return
    }
    PhaseNotice(item.phase,"Interface preview. Data entry and execution will be enabled after the underlying feature is implemented and tested.")
    when(item) {
        Workspace.GNSS -> FieldPanel {
            FixIndicator(position.fix)
            Text("Position source: not connected")
            FieldMetric("Easting",position.easting,Modifier.fillMaxWidth())
            FieldMetric("Northing",position.northing,Modifier.fillMaxWidth())
            FieldMetric("Elevation",position.elevation,Modifier.fillMaxWidth())
            FieldMetric("Horizontal accuracy",position.horizontalAccuracy,Modifier.fillMaxWidth())
        }
        Workspace.SATELLITES -> FieldPanel {
            EmptyPlot("No satellite observations",true)
            Text("Satellites in use: —")
            Text("HDOP / VDOP / PDOP: —")
        }
        Workspace.STAKEOUT -> FieldPanel {
            EmptyPlot("No target or position",true)
            Text("Distance to target: —")
            Text("Grid bearing: —")
        }
        Workspace.BASEMAP,Workspace.CAD -> EmptyPlot("No spatial data loaded")
        Workspace.RECEIVER,Workspace.NTRIP -> FieldPanel {
            Text("Connection status",style=MaterialTheme.typography.labelMedium)
            Text("Disconnected",style=MaterialTheme.typography.titleLarge)
        }
        Workspace.DIAGNOSTICS -> FieldPanel {
            Text("Build: "+BuildStage.label)
            Text("Hardware engine: not connected")
            Text("No connection logs available")
        }
        else -> Unit
    }
    if(item.fields.isNotEmpty()) FieldPanel {
        Text("Configuration",style=MaterialTheme.typography.titleLarge)
        item.fields.forEach { label ->
            OutlinedTextField(value="",onValueChange={},label={Text(label)},enabled=false,modifier=Modifier.fillMaxWidth(),singleLine=true)
        }
    }
    Button(onClick={},enabled=false,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("workspace-action")) {Text(item.action)}
    OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Back to workspace")}
}
