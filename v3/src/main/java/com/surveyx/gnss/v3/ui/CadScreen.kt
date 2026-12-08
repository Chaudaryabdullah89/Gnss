package com.surveyx.gnss.v3.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream

@Composable internal fun CadScreen(){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var drawing by remember{mutableStateOf<CadDrawing?>(null)}
    var error by remember{mutableStateOf<String?>(null)}
    var loading by remember{mutableStateOf(false)}
    var hidden by remember{mutableStateOf(setOf<String>())}
    var layerQuery by remember{mutableStateOf("")}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            loading=true;drawing=null;error=null;hidden=emptySet()
            scope.launch{
                try{
                    drawing=withContext(Dispatchers.IO){
                        val stream=context.contentResolver.openInputStream(uri)?:error("Cannot open file")
                        val text=stream.use{input->
                            val out=ByteArrayOutputStream();val buf=ByteArray(8192)
                            while(true){
                                val n=input.read(buf);if(n<0)break
                                require(out.size()+n<=4_000_000){"File exceeds 4 MB limit"}
                                out.write(buf,0,n)
                            }
                            out.toString("UTF-8")
                        }
                        Dxf.parse(text)
                    }
                }catch(e:Exception){if(e is CancellationException)throw e;error=e.message?:"Unable to read drawing"}
                finally{loading=false}
            }
        }
    }
    SectionTitle("CAD viewer","On-device ASCII DXF inspection")
    FieldPanel{
        Text("Supports LINE, POINT and straight LWPOLYLINE entities. Unsupported geometry is counted, not silently approximated.")
        Text("Read-only preview in drawing units. No CRS transformation, DWG support or project overlay yet.")
        Button(onClick={picker.launch(arrayOf("*/*"))},enabled=!loading,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(if(loading)"Reading drawing…" else "Open local DXF")}
        OutlinedButton(onClick={drawing=null;error=null;hidden=emptySet()},enabled=!loading&&drawing!=null,modifier=Modifier.fillMaxWidth()){Text("Close drawing")}
    }
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    drawing?.let{d->
        val layers=remember(d){d.shapes.map{it.layer}.distinct().sorted()}
        val visible=remember(d,hidden){d.shapes.filter{it.layer !in hidden}}
        FieldPanel{
            Text("Drawing preview",style=MaterialTheme.typography.titleLarge)
            Text("Loaded entities: "+d.shapes.size+" • Unsupported: "+d.skipped)
            Text("Drawing units: "+when(d.units){1->"inches";2->"feet";4->"millimetres";5->"centimetres";6->"metres";else->"unspecified or other (INSUNITS="+(d.units?:"—")+")"})
            CivilPlot(visible)
            Text("Visible entities: "+visible.size)
        }
        FieldPanel{
            Text("Drawing layers",style=MaterialTheme.typography.titleLarge)
            OutlinedTextField(layerQuery,{layerQuery=it},label={Text("Find layer")},modifier=Modifier.fillMaxWidth())
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton(onClick={hidden=emptySet()}){Text("Show all")}
                OutlinedButton(onClick={hidden=layers.toSet()}){Text("Hide all")}
            }
            val matches=layers.filter{it.contains(layerQuery,true)}
            matches.take(30).forEach{layer->Row(Modifier.fillMaxWidth()){
                Text(layer,Modifier.weight(1f));Switch(checked=layer !in hidden,onCheckedChange={on->hidden=if(on)hidden-layer else hidden+layer})
            }}
            if(matches.size>30)Text("First 30 matching layers; search to narrow.")
        }
    }
}
