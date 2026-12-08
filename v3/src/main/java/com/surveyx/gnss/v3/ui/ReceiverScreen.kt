package com.surveyx.gnss.v3.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.data.ExternalReceiver

@Composable internal fun ReceiverScreen(item:Workspace,receiver:ExternalReceiver,prepare:()->Unit,paired:()->Unit) {
    val state by receiver.state.collectAsState()
    val devices by receiver.devices.collectAsState()
    SectionTitle(item.title,item.subtitle)
    FieldPanel {
        Text(state.message,style=MaterialTheme.typography.titleLarge)
        FixIndicator(state.position.fix)
        Text("Receiver reported • "+state.position.accuracyKind)
        FieldMetric("Horizontal accuracy",state.position.horizontalAccuracy,Modifier.fillMaxWidth())
        Text("HDOP: "+(state.position.hdop?.toString()?:"—")+" • Correction age: "+(state.position.correctionAge?.toString()?:"—")+" s")
        if(state.connected || state.connecting) OutlinedButton(onClick={receiver.disconnect()},modifier=Modifier.fillMaxWidth()){Text("Disconnect receiver")}
    }
    if(item==Workspace.RECEIVER) {
        var host by rememberSaveable{mutableStateOf("")}
        var port by rememberSaveable{mutableStateOf("9000")}
        FieldPanel {
            Text("Bluetooth Classic SPP",style=MaterialTheme.typography.titleLarge)
            Text("Pair your receiver in Android Bluetooth settings first.")
            Button(onClick=paired,modifier=Modifier.fillMaxWidth()){Text("List paired receivers")}
            devices.forEach{d->OutlinedButton(onClick={prepare();receiver.connectBluetooth(d.address)},enabled=!state.connecting,modifier=Modifier.fillMaxWidth()){Text(d.name+" • "+d.address)}}
        }
        FieldPanel {
            Text("TCP receiver",style=MaterialTheme.typography.titleLarge)
            OutlinedTextField(host,{host=it},label={Text("Receiver host")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(port,{port=it},label={Text("Port")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Button(onClick={prepare();receiver.connectTcp(host.trim(),port.toInt())},enabled=!state.connecting && host.isNotBlank() && port.toIntOrNull()?.let{it in 1..65535}==true,modifier=Modifier.fillMaxWidth()){Text("Connect TCP")}
            Text("BLE and USB OTG require additional receiver-specific adapters and are not enabled yet.")
        }
    } else if(item==Workspace.NTRIP) {
        var host by rememberSaveable{mutableStateOf("")}
        var port by rememberSaveable{mutableStateOf("2101")}
        var mount by rememberSaveable{mutableStateOf("")}
        var user by remember{mutableStateOf("")}
        var pass by remember{mutableStateOf("")}
        var tls by rememberSaveable{mutableStateOf(true)}
        var sendGga by rememberSaveable{mutableStateOf(false)}
        FieldPanel {
            Text(state.correction)
            Text("Forwarded bytes: "+state.correctionBytes)
            OutlinedTextField(host,{host=it},label={Text("Caster host")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            OutlinedTextField(port,{port=it},label={Text("Port")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            OutlinedTextField(mount,{mount=it},label={Text("Mountpoint")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            OutlinedTextField(user,{user=it},label={Text("Username")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            OutlinedTextField(pass,{pass=it},label={Text("Password")},modifier=Modifier.fillMaxWidth(),singleLine=true,visualTransformation=PasswordVisualTransformation())
            Row{Switch(tls,{tls=it});Text("TLS encryption",Modifier.padding(12.dp))}
            Row{Switch(sendGga,{sendGga=it});Text("Send receiver GGA location to caster",Modifier.padding(12.dp))}
            Text("Corrections require an internet connection. Credentials stay in memory. Location is sent only if GGA sharing is enabled; unencrypted GGA is visible on the network.")
            Button(onClick={receiver.startCorrections(Caster(host.trim(),port.toInt(),mount.trim(),user,pass,tls,sendGga));pass=""},enabled=state.connected && !state.correcting && port.toIntOrNull()?.let{it in 1..65535}==true && host.isNotBlank() && mount.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("Start corrections")}
            OutlinedButton(onClick=receiver::stopCorrections,enabled=state.correcting,modifier=Modifier.fillMaxWidth()){Text("Stop corrections")}
            Text("NTRIP v1 / non-chunked HTTP streams. Forwarded bytes do not prove an RTK fix.")
        }
    } else FieldPanel {
        Text("Build "+BuildStage.label)
        Text("Receiver: "+state.message)
        Text("Corrections: "+state.correction)
        Text("Raw logging and vendor commands are not enabled.")
    }
}
