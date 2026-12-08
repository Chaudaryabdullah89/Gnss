package com.surveyx.gnss.v3.data

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.surveyx.gnss.v3.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.*
import java.net.*
import java.util.UUID
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class ExternalReceiver(context:Context,private val scope:CoroutineScope) {
    private val app=context.applicationContext
    private val adapter get()=(app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private val mutable=MutableStateFlow(ReceiverState())
    val state=mutable.asStateFlow()
    private val devicesMutable=MutableStateFlow<List<ReceiverDevice>>(emptyList())
    val devices=devicesMutable.asStateFlow()
    private var job:Job?=null
    private var correctionJob:Job?=null
    @Volatile private var generation=0
    @Volatile private var correctionGeneration=0
    @Volatile private var transport:Closeable?=null
    @Volatile private var casterSocket:Socket?=null
    @Volatile private var output:OutputStream?=null
    @Volatile private var gga:Pair<String,Long>?=null
    private val lock=Any()
    fun permitted()=Build.VERSION.SDK_INT<31 || ContextCompat.checkSelfPermission(app,Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED
    @Suppress("MissingPermission")
    fun paired(){
        if(!permitted()){mutable.update{it.copy(message="Bluetooth permission required")};return}
        try {
            val a=adapter ?: error("Bluetooth unavailable")
            require(a.isEnabled){"Enable Bluetooth in Android settings"}
            devicesMutable.value=a.bondedDevices.map{ReceiverDevice(it.name?:"Receiver",it.address)}.sortedBy{it.name}
            if(!mutable.value.connected && !mutable.value.connecting)mutable.update{it.copy(message="Select a paired SPP receiver")}
        }catch(e:Exception){devicesMutable.value=emptyList();mutable.update{it.copy(message=e.message?:"Bluetooth unavailable")}}
    }
    @Suppress("MissingPermission")
    fun connectBluetooth(address:String){
        if(!permitted()){mutable.update{it.copy(message="Bluetooth permission required")};return}
        connect {
            val a=adapter ?: error("Bluetooth unavailable")
            require(a.isEnabled){"Enable Bluetooth first"}
            val s=a.getRemoteDevice(address).createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"))
            attach(s);s.connect();s.inputStream to s.outputStream
        }
    }
    fun connectTcp(host:String,port:Int){
        if(!host.matches(Regex("[A-Za-z0-9.-]{1,253}")) || port !in 1..65535){mutable.update{it.copy(message="Invalid receiver host or port")};return}
        connect {
            val s=Socket();attach(s);s.connect(InetSocketAddress(host,port),10000)
            s.getInputStream() to s.getOutputStream()
        }
    }
    private inner class Session(private val token:Int){
        fun attach(s:Closeable){
            synchronized(lock){
                if(token!=generation){s.close();throw CancellationException("Disconnected")}
                transport=s
            }
        }
    }
    private fun connect(open:Session.()->Pair<InputStream,OutputStream>){
        disconnect()
        val token=generation
        mutable.value=ReceiverState(connecting=true,message="Connecting receiver")
        job=scope.launch {
            val watchdog=launch {
                delay(15000)
                if(token==generation && mutable.value.connecting)disconnect("Receiver connection timed out")
            }
            val freshness=launch {
                while(isActive){delay(1000);val last=gga
                    if(token==generation && mutable.value.connected && last!=null && SystemClock.elapsedRealtime()-last.second>5000){
                        mutable.update{if(token==generation)it.copy(position=PositionStatus(source="Receiver"),message="Receiver position stale")else it}
                    }
                }
            }
            try {
                withContext(Dispatchers.IO){
                    val (input,out)=Session(token).open()
                    synchronized(lock){if(token!=generation)throw CancellationException();output=out}
                    mutable.update{if(token==generation)it.copy(connecting=false,connected=true,message="Connected; waiting for NMEA")else it}
                    var current:Gga?=null;var gst:Gst?=null;var gstAt=0L;var received=0L;var lastEpoch:String?=null
                    val buffer=ByteArrayOutputStream(300)
                    while(token==generation){
                        val b=input.read();if(b<0)throw EOFException("Receiver disconnected")
                        if(b==36) { buffer.reset();buffer.write(b);continue }
                        if(buffer.size()==0)continue
                        if(b==10){
                            val line=buffer.toString("US-ASCII").trimEnd('\r');buffer.reset()
                            val parsed=Nmea.gga(line)
                            if(parsed!=null){
                                val now=SystemClock.elapsedRealtime()
                                // Repeated GGA epochs must not refresh the observation or count as new samples.
                                if(parsed.fix!=FixState.NO_FIX && lastEpoch?.let{Nmea.sameEpoch(it,parsed.utc)}==true)continue
                                lastEpoch=parsed.utc
                                current=parsed;received=System.currentTimeMillis()
                                if(token!=generation)break
                                if(parsed.fix!=FixState.NO_FIX)gga=parsed.raw to now else gga=null
                                // GST must have been received in this epoch; clear older matches.
                                val p=Nmea.position(parsed,gst?.takeIf{now-gstAt in 0..2000 && Nmea.sameEpoch(it.utc,parsed.utc)},received)
                                gst=null
                                mutable.update{if(token==generation)it.copy(position=p,message="Receiver "+p.fix.label)else it}
                            }else Nmea.gst(line)?.let{value->
                                gst=value;gstAt=SystemClock.elapsedRealtime()
                                val g=current
                                if(g!=null && System.currentTimeMillis()-received in 0..2000 && Nmea.sameEpoch(g.utc,value.utc)){
                                    val p=Nmea.position(g,value,received)
                                    mutable.update{if(token==generation)it.copy(position=p)else it}
                                }
                            }
                        }else if(buffer.size()<300)buffer.write(b) else buffer.reset()
                    }
                }
            }catch(e:Exception){
                if(e is CancellationException)throw e
                if(token==generation)disconnect(e.message?:"Receiver connection failed")
            }finally{watchdog.cancel();freshness.cancel()}
        }
    }
    fun disconnect(message:String="Disconnected"){
        generation++
        stopCorrections()
        synchronized(lock){runCatching{transport?.close()};transport=null;output=null}
        gga=null;job?.cancel();job=null
        mutable.value=ReceiverState(message=message)
    }
    private fun readLine(input:InputStream):String{
        val b=ByteArrayOutputStream()
        while(b.size()<8192){
            val x=input.read();if(x<0)throw EOFException("Caster closed connection")
            if(x==10)return b.toString("US-ASCII").trimEnd('\r')
            b.write(x)
        }
        throw IOException("Caster header too long")
    }
    fun startCorrections(config:Caster){
        if(!mutable.value.connected){mutable.update{it.copy(correction="Connect receiver first")};return}
        try{config.validate()}catch(e:Exception){mutable.update{it.copy(correction=e.message?:"Invalid caster settings")};return}
        stopCorrections()
        val token=correctionGeneration
        val receiverToken=generation
        mutable.update{it.copy(correcting=true,correction="Connecting caster",correctionBytes=0)}
        correctionJob=scope.launch(Dispatchers.IO){
            var socket:Socket?=null
            try{
                val plain=Socket();socket=plain
                synchronized(lock){if(token!=correctionGeneration){plain.close();throw CancellationException()};casterSocket=plain}
                plain.connect(InetSocketAddress(config.host,config.port),10000);plain.soTimeout=15000
                if(config.tls){
                    val ssl=(SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(plain,config.host,config.port,true) as SSLSocket
                    val params=ssl.sslParameters;params.endpointIdentificationAlgorithm="HTTPS";ssl.sslParameters=params
                    socket=ssl
                    synchronized(lock){if(token!=correctionGeneration){ssl.close();throw CancellationException()};casterSocket=ssl}
                    ssl.startHandshake()
                }
                val s=socket ?: error("Caster unavailable")
                val input=BufferedInputStream(s.getInputStream());val out=s.getOutputStream()
                val auth=if(config.username.isNotEmpty()||config.password.isNotEmpty())"Authorization: Basic "+android.util.Base64.encodeToString((config.username+":"+config.password).toByteArray(Charsets.UTF_8),android.util.Base64.NO_WRAP)+"\r\n" else ""
                out.write(("GET /"+config.mount+" HTTP/1.0\r\nHost: "+config.host+":"+config.port+"\r\nUser-Agent: NTRIP SurveyX/3.0\r\n"+auth+"Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII));out.flush()
                val response=readLine(input)
                if(response.startsWith("HTTP/")){
                    require(response.matches(Regex("HTTP/\\S+ 200(?: .*)?"))){"Caster rejected request"}
                    var count=0
                    while(true){
                        val header=readLine(input);if(header.isEmpty())break
                        require(++count<=100){"Too many headers"}
                        val lower=header.lowercase(java.util.Locale.ROOT)
                        require(!(lower.startsWith("transfer-encoding:") && lower.contains("chunked"))){"Chunked NTRIP v2 is not supported"}
                        require(!(lower.startsWith("content-type:") && (lower.contains("text/")||lower.contains("sourcetable")))){"Caster returned text"}
                    }
                }else require(response=="ICY 200 OK"){"Caster rejected request"}
                s.soTimeout=1000
                var lastData=SystemClock.elapsedRealtime();var lastGga=0L;var total=0L
                val bytes=ByteArray(4096)
                while(isActive && token==correctionGeneration && receiverToken==generation){
                    val now=SystemClock.elapsedRealtime()
                    val fix=gga
                    if(config.sendGga && fix!=null && now-fix.second<5000 && now-lastGga>=5000){
                        out.write((fix.first+"\r\n").toByteArray(Charsets.US_ASCII));out.flush();lastGga=now
                    }
                    try{
                        val n=input.read(bytes);if(n<0)throw EOFException("Correction stream ended")
                        if(n==0)continue
                        if(token!=correctionGeneration || receiverToken!=generation)break
                        val target=output ?: throw IOException("Receiver disconnected")
                        target.write(bytes,0,n);target.flush();total+=n;lastData=SystemClock.elapsedRealtime()
                        mutable.update{if(token==correctionGeneration)it.copy(correction="Correction bytes forwarded; verify receiver fix",correctionBytes=total)else it}
                    }catch(e:SocketTimeoutException){if(now-lastData>30000)throw IOException("No correction data for 30 seconds")}
                }
            }catch(e:Exception){
                if(e is CancellationException)throw e
                if(token==correctionGeneration)mutable.update{it.copy(correcting=false,correction="Corrections stopped: "+(e.message?:"connection failed"))}
            }finally{
                runCatching{socket?.close()}
                synchronized(lock){if(token==correctionGeneration)casterSocket=null}
                if(token==correctionGeneration)mutable.update{it.copy(correcting=false)}
            }
        }
    }
    fun stopCorrections(){
        correctionGeneration++
        synchronized(lock){runCatching{casterSocket?.close()};casterSocket=null}
        correctionJob?.cancel();correctionJob=null
        mutable.update{it.copy(correcting=false,correction="Corrections stopped",correctionBytes=0)}
    }
}
