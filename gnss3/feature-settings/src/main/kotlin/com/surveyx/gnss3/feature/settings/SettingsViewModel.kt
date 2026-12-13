package com.surveyx.gnss3.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.ProjectRepository
import com.surveyx.gnss3.data.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(private val repo: ProjectRepository, private val settings: SettingsStore) : ViewModel() {
    private val codes = repo.current.flatMapLatest { p -> if (p == null) flowOf(emptyList()) else repo.codes(p.id) }
    val state: StateFlow<SettingsUiState> = combine(repo.current, codes, settings.settings) { p, c, s ->
        SettingsUiState(p?.name ?: "", p?.crs, c.size, s.appearance, s.gloveMode, s.positionSource)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun rename(name: String) = viewModelScope.launch { repo.current.first()?.let { repo.rename(it.id, name) } }
    fun setCrs(crs: String) = viewModelScope.launch { repo.current.first()?.let { repo.setCrs(it.id, crs) } }
    fun setAppearance(v: String) = viewModelScope.launch { settings.setAppearance(v) }
    fun setGlove(v: Boolean) = viewModelScope.launch { settings.setGloveMode(v) }
    fun redoFirstStart() = viewModelScope.launch { settings.setFirstStartDone(false) }
}
