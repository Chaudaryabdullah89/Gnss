package com.surveyx.gnss.v3.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.surveyx.gnss.v3.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class PhoneGnss(context:Context) {
    private val app=context.applicationContext
    private val manager=app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val handler=Handler(Looper.getMainLooper())
    private val mutable=MutableStateFlow(PhoneGnssState())
    val state=mutable.asStateFlow()
    private var fixNanos:Long?=null
    private var satelliteNanos:Long?=null
    private var listener:LocationListener?=null
    private var statusCallback:GnssStatus.Callback?=null
    private var generation=0
    private val tick=object:Runnable {
        override fun run() {
            if(!mutable.value.running) return
            val now=SystemClock.elapsedRealtimeNanos()
            val old=mutable.value
            var next=old
            if(fixNanos?.let{!freshFix(now-it)}==true) {
                next=next.copy(position=PositionStatus(satellites=old.position.satellites),message="Position stale; waiting for a fresh fix")
                fixNanos=null
            }
            if(satelliteNanos?.let{!freshFix(now-it)}==true) {
                next=next.copy(satellites=emptyList(),satelliteStatusAvailable=false,position=next.position.copy(satellites=null))
                satelliteNanos=null
            }
            mutable.value=next
            handler.postDelayed(this,1000)
        }
    }
    @Suppress("MissingPermission")
    fun start() {
        stop()
        if(ContextCompat.checkSelfPermission(app,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            mutable.value=PhoneGnssState(message="Precise location permission required");return
        }
        if(!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            mutable.value=PhoneGnssState(message="Enable device location in Android settings");return
        }
        val token=generation
        mutable.value=PhoneGnssState(running=true,message="Waiting for phone GNSS fix")
        val l=object:LocationListener {
            override fun onLocationChanged(location:Location) {
                if(token!=generation || !mutable.value.running) return
                val mock=if(Build.VERSION.SDK_INT>=31) location.isMock else location.isFromMockProvider
                if(mock || !freshFix(SystemClock.elapsedRealtimeNanos()-location.elapsedRealtimeNanos) || !location.latitude.isFinite() || !location.longitude.isFinite() || location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) {
                    fixNanos=null
                    mutable.value=mutable.value.copy(position=PositionStatus(satellites=mutable.value.position.satellites),message="Rejected mock, invalid or stale position")
                    return
                }
                val grid=runCatching{Utm.project(location.latitude,location.longitude)}.getOrNull()
                val previous=mutable.value
                fixNanos=location.elapsedRealtimeNanos
                mutable.value=previous.copy(message="Phone GNSS • not RTK",position=PositionStatus(
                    fix=FixState.PHONE,easting=grid?.easting,northing=grid?.northing,
                    elevation=location.altitude.takeIf{location.hasAltitude() && it.isFinite()},
                    horizontalAccuracy=location.accuracy.toDouble().takeIf{location.hasAccuracy() && it.isFinite() && it>=0},
                    satellites=previous.position.satellites,latitude=location.latitude,longitude=location.longitude,
                    verticalAccuracy=location.verticalAccuracyMeters.toDouble().takeIf{location.hasVerticalAccuracy() && it.isFinite() && it>=0},
                    crs=grid?.let{"EPSG:"+it.epsg},timestampMillis=location.time
                ))
            }
            override fun onProviderDisabled(provider:String) { if(token==generation) stop("Device location disabled") }
            override fun onProviderEnabled(provider:String) {}
        }
        listener=l
        val cb=object:GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(s:GnssStatus) {
                if(token!=generation || !mutable.value.running) return
                val values=(0 until s.satelliteCount).map { i ->
                    val name=when(s.getConstellationType(i)) {
                        GnssStatus.CONSTELLATION_GPS->"GPS";GnssStatus.CONSTELLATION_GLONASS->"GLONASS";GnssStatus.CONSTELLATION_GALILEO->"Galileo";GnssStatus.CONSTELLATION_BEIDOU->"BeiDou";GnssStatus.CONSTELLATION_QZSS->"QZSS";GnssStatus.CONSTELLATION_SBAS->"SBAS";GnssStatus.CONSTELLATION_IRNSS->"NavIC";else->"Other"
                    }
                    Satellite(name,s.getSvid(i),s.getAzimuthDegrees(i),s.getElevationDegrees(i),s.getCn0DbHz(i),s.usedInFix(i))
                }
                satelliteNanos=SystemClock.elapsedRealtimeNanos()
                mutable.value=mutable.value.copy(satellites=values,satelliteStatusAvailable=true,position=mutable.value.position.copy(satellites=values.count{it.used}))
            }
        }
        statusCallback=cb
        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,l,Looper.getMainLooper())
            try { if(!manager.registerGnssStatusCallback(cb,handler)) statusCallback=null } catch(e:RuntimeException) { statusCallback=null }
            handler.postDelayed(tick,1000)
        } catch(e:RuntimeException) { stop("Unable to start GNSS: "+(e.message?:"device unavailable")) }
    }
    fun stop(message:String="GNSS engine not connected") {
        generation++
        handler.removeCallbacks(tick)
        listener?.let{runCatching{manager.removeUpdates(it)}}
        statusCallback?.let{runCatching{manager.unregisterGnssStatusCallback(it)}}
        listener=null;statusCallback=null;fixNanos=null;satelliteNanos=null
        mutable.value=PhoneGnssState(message=message)
    }
}
