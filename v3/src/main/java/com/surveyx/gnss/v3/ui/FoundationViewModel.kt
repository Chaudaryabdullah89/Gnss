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
    val gnssState = gnss.state
    val collection = CollectionController(app,viewModelScope,gnssState)
    fun startGnss() { gnss.start() }
    fun stopGnss() { collection.stop(); gnss.stop() }
    override fun onCleared() { collection.stop(); gnss.stop(); super.onCleared() }
    fun setAppearance(value: Appearance) { viewModelScope.launch { try { preferences.setAppearance(value) } catch(e: IOException) { _error.value="Unable to save appearance. Try again." } } }
    fun finishIntro() { viewModelScope.launch { try { preferences.finishIntro() } catch(e: IOException) { _error.value="Unable to save introduction preference. Try again." } } }
    fun clearError() { _error.value=null }
}
