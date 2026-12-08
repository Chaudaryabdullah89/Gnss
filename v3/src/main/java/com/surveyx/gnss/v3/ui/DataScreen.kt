package com.surveyx.gnss.v3.ui
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.data.*
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream

private enum class ExportKind(val label:String,val ext:String) {
    CSV("SurveyX CSV","csv"),PNEZD("PNEZD TXT","txt"),PENZD("PENZD TXT","txt"),XYZ("XYZ","xyz"),
    DXF("DXF points","dxf"),KML("KML","kml"),GEOJSON("GeoJSON","geojson"),BACKUP("Full JSON backup","json"),PDF("Survey PDF report","pdf")
}
@Composable internal fun DataScreen(item:Workspace,local:CollectionUi,controller:CollectionController) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var message by rememberSaveable{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var format by rememberSaveable{mutableStateOf(PointFormat.CSV)}
    var crs by rememberSaveable{mutableStateOf(local.survey.active?.crs?:"")}
    var name by rememberSaveable{mutableStateOf("Imported project")}
    var title by rememberSaveable{mutableStateOf("Survey observations")}
    var kind by rememberSaveable{mutableStateOf(if(item==Workspace.REPORTS)ExportKind.PDF else ExportKind.CSV)}
    var restore by rememberSaveable{mutableStateOf(false)}
    var pendingText by remember{mutableStateOf<String?>(null)}
    var pendingProject by remember{mutableStateOf<LocalProject?>(null)}
    var pendingBackup by remember{mutableStateOf<LocalSurvey?>(null)}
    var pendingBytes by remember{mutableStateOf<ByteArray?>(null)}
    var pendingFilename by rememberSaveable{mutableStateOf("")}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            busy=true;message=""
            val importFormat=format;val importCrs=crs.trim().uppercase(java.util.Locale.ROOT);val importName=name;val isBackup=restore
            scope.launch{
                try{
                    val text=withContext(Dispatchers.IO){
                        val stream=context.contentResolver.openInputStream(uri)?:error("Cannot open file")
                        stream.use{input->
                            val out=ByteArrayOutputStream();val buf=ByteArray(8192)
                            while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=16_000_000){"File exceeds 16 MB limit"};out.write(buf,0,n)}
                            out.toString("UTF-8")
                        }
                    }
                    if(isBackup)pendingBackup=withContext(Dispatchers.Default){SurveyJson.decode(text)}
                    else pendingProject=withContext(Dispatchers.Default){Interchange.importPoints(text,importFormat,importCrs,importName)}
                }catch(e:Exception){if(e is CancellationException)throw e;message=e.message?:"Import failed"}
                finally{busy=false}
            }
        }
    }
    val writer=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        val bytes=pendingBytes;pendingBytes=null
        if(uri!=null&&bytes!=null){
            busy=true
            scope.launch {
                try{
                    withContext(Dispatchers.IO){(context.contentResolver.openOutputStream(uri,"wt")?:error("Cannot open destination")).use{it.write(bytes)}}
                    message="Export saved to selected location"
                }catch(e:Exception){if(e is CancellationException)throw e;message=e.message?:"Export failed; destination may contain a partial file"}
                finally{busy=false}
            }
        }else if(uri!=null){message="Export session lost; retry"}
    }
    SectionTitle(item.title,item.subtitle)
    Text(local.message)
    if(message.isNotBlank())Text(message)
    val enabled=local.ready&&local.mode==null&&!busy
    if(item==Workspace.DATA) FieldPanel {
        Text("Import points",style=MaterialTheme.typography.titleLarge)
        Text("Creates a new project. Imported points have unknown accuracy and are marked unverified.")
        PointFormat.entries.forEach{f->Row{RadioButton(selected=format==f,onClick={format=f},enabled=!busy);Text(f.name,Modifier.padding(top=12.dp))}}
        Text("CSV: SurveyX header. PENZD: ID,E,N,H,code. PNEZD: ID,N,E,H,code. XYZ: E N H. Heights must use a consistent reference.")
        OutlinedTextField(name,{name=it},label={Text("New project name")},enabled=!busy,modifier=Modifier.fillMaxWidth())
        OutlinedTextField(crs,{crs=it},label={Text("UTM CRS e.g. EPSG:32643")},enabled=!busy,modifier=Modifier.fillMaxWidth())
        Button(onClick={restore=false;picker.launch(arrayOf("*/*"))},enabled=enabled&&Interchange.validCrs(crs.trim().uppercase(java.util.Locale.ROOT))&&name.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("Choose point file")}
        HorizontalDivider()
        Text("Restore backup",style=MaterialTheme.typography.titleLarge)
        Text("Adds project copies including deleted points; does not overwrite existing data.")
        OutlinedButton(onClick={restore=true;picker.launch(arrayOf("*/*"))},enabled=enabled,modifier=Modifier.fillMaxWidth()){Text("Choose JSON backup")}
    }
    FieldPanel {
        Text(if(item==Workspace.REPORTS)"PDF survey report" else "Export data",style=MaterialTheme.typography.titleLarge)
        val project=local.survey.active
        Text("Active project: "+(project?.name?:"None"))
        if(item==Workspace.DATA) ExportKind.entries.filter{it!=ExportKind.PDF}.forEach{k->Row{RadioButton(selected=kind==k,onClick={kind=k},enabled=!busy);Text(k.label,Modifier.padding(top=12.dp))}}
        else OutlinedTextField(title,{title=it},label={Text("Report title")},enabled=!busy,modifier=Modifier.fillMaxWidth())
        Text("CSV includes source metadata; JSON backup preserves all projects and trash. KML and GeoJSON are horizontal WGS84 exports. DXF, XYZ and five-column formats require known heights.")
        Text("Choose a local folder to keep data on-device. Android may also show cloud providers; the app does not upload files itself.")
        Button(onClick={
            val selected=if(item==Workspace.REPORTS)ExportKind.PDF else kind
            val snapshot=local.survey;val reportTitle=title
            busy=true;message=""
            scope.launch {
                try{
                    val bytes=withContext(Dispatchers.IO){
                        if(selected==ExportKind.BACKUP)SurveyJson.encode(snapshot).toByteArray(Charsets.UTF_8)
                        else {
                            val p=requireNotNull(snapshot.active){"Select a project first"}
                            when(selected){
                                ExportKind.PDF->ByteArrayOutputStream().also{SurveyReport.write(p,reportTitle,it)}.toByteArray()
                                ExportKind.DXF->Interchange.dxf(p).toByteArray(Charsets.UTF_8)
                                ExportKind.KML->SpatialExport.kml(p).toByteArray(Charsets.UTF_8)
                                ExportKind.GEOJSON->SpatialExport.geojson(p).toByteArray(Charsets.UTF_8)
                                else->Interchange.export(p,PointFormat.valueOf(selected.name)).toByteArray(Charsets.UTF_8)
                            }
                        }
                    }
                    pendingBytes=bytes
                    val base=(if(selected==ExportKind.BACKUP)"SurveyX-backup" else project?.name?:"SurveyX").replace(Regex("[^A-Za-z0-9_-]"),"_").take(70)
                    pendingFilename=base+"."+selected.ext
                    writer.launch(pendingFilename)
                }catch(e:Exception){if(e is CancellationException)throw e;message=e.message?:"Cannot prepare export"}
                finally{busy=false}
            }
        },enabled=enabled&&(kind==ExportKind.BACKUP&&item==Workspace.DATA||project!=null),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(if(busy)"Processing…" else "Save file")}
    }
    pendingProject?.let{p->AlertDialog(onDismissRequest={pendingProject=null},title={Text("Import "+p.points.size+" points?")},text={Text(p.name+" • "+p.crs+" • unknown accuracy. Confirm the coordinate and height reference.")},confirmButton={TextButton(onClick={controller.importProject(p);pendingProject=null},enabled=enabled){Text("Import")}},dismissButton={TextButton(onClick={pendingProject=null}){Text("Cancel")}})}
    pendingBackup?.let{b->AlertDialog(onDismissRequest={pendingBackup=null},title={Text("Restore "+b.projects.size+" project copies?")},text={Text("Existing projects will be kept.")},confirmButton={TextButton(onClick={controller.restoreBackup(b);pendingBackup=null},enabled=enabled){Text("Restore copies")}},dismissButton={TextButton(onClick={pendingBackup=null}){Text("Cancel")}})}
}
