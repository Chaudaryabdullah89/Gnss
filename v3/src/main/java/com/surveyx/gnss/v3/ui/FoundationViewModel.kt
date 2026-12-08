package com.surveyx.gnss.v3.ui
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss.v3.core.Appearance
import com.surveyx.gnss.v3.core.PositionStatus
import com.surveyx.gnss.v3.data.Preferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
class FoundationViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = Preferences(app)
    val appearance = preferences.appearance.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Appearance.SYSTEM)
    val position = PositionStatus()
    fun setAppearance(value: Appearance) { viewModelScope.launch { preferences.setAppearance(value) } }
}
