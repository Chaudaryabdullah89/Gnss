package com.surveyx.gnss.v3.ui
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss.v3.core.Appearance
import com.surveyx.gnss.v3.core.PositionStatus
import com.surveyx.gnss.v3.data.Preferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
class FoundationViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = Preferences(app)
    val appearance = preferences.appearance.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Appearance.SYSTEM)
    val introSeen = preferences.introSeen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val gnss = com.surveyx.gnss.v3.data.PhoneGnss(app)
    val receiver = com.surveyx.gnss.v3.data.ExternalReceiver(app,viewModelScope)
    val gnssState = kotlinx.coroutines.flow.combine(gnss.state,receiver.state) { phone, external ->
        if(external.connected || external.connecting) com.surveyx.gnss.v3.core.PhoneGnssState(running=external.connected,message=external.message,position=external.position) else phone
    }.stateIn(viewModelScope,SharingStarted.Eagerly,com.surveyx.gnss.v3.core.PhoneGnssState())
    val collection = CollectionController(app,viewModelScope,gnssState)
    fun startGnss() { collection.stop(); receiver.disconnect(); gnss.start() }
    fun prepareReceiver() { collection.stop(); gnss.stop(); receiver.disconnect() }
    fun stopGnss() { collection.stop(); gnss.stop(); receiver.disconnect() }
    override fun onCleared() { collection.stop(); gnss.stop(); receiver.disconnect(); super.onCleared() }
    fun setAppearance(value: Appearance) { viewModelScope.launch { try { preferences.setAppearance(value) } catch(e: IOException) { _error.value="Unable to save appearance. Try again." } } }
    fun finishIntro() { viewModelScope.launch { try { preferences.finishIntro() } catch(e: IOException) { _error.value="Unable to save introduction preference. Try again." } } }
    fun permissionDenied() { stopGnss(); _error.value="Precise location permission is required for phone GNSS." }
    fun bluetoothDenied() { _error.value="Bluetooth connection permission is required." }
    fun clearError() { _error.value=null }
}
