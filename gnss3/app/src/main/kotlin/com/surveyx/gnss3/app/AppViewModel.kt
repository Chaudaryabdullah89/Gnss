package com.surveyx.gnss3.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.AppSettings
import com.surveyx.gnss3.data.PositionSource
import com.surveyx.gnss3.data.ProjectRepository
import com.surveyx.gnss3.data.SettingsStore
import com.surveyx.gnss3.model.PositionStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(private val settings: SettingsStore, private val repo: ProjectRepository, position: PositionSource) : ViewModel() {
    /** null until the saved settings are read, so the app never flashes the wrong screen */
    val app: StateFlow<AppSettings?> = settings.settings.map<AppSettings, AppSettings?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val status: StateFlow<PositionStatus> = position.status

    fun rememberTab(tab: String) = viewModelScope.launch { settings.setLastTab(tab) }

    /** The guided start: name, coordinate system (or later), position source */
    fun finishFirstStart(name: String, crs: String?, source: String) = viewModelScope.launch {
        val id = repo.create(name.ifBlank { "My first project" }, crs)
        settings.setCurrentProject(id); settings.setPositionSource(source); settings.setFirstStartDone(true)
    }
    fun skipFirstStart() = viewModelScope.launch { repo.ensureCurrent(); settings.setFirstStartDone(true) }
}
