package com.surveyx.gnss3.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.PositionSource
import com.surveyx.gnss3.data.ProjectRepository
import com.surveyx.gnss3.model.aciToRgb
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MapViewModel @Inject constructor(repo: ProjectRepository, position: PositionSource) : ViewModel() {
    val state: StateFlow<MapUiState> = repo.current.flatMapLatest { p ->
        if (p == null) flowOf(MapUiState())
        else combine(repo.points(p.id), repo.codes(p.id), position.status) { pts, codes, st ->
            val col = codes.associate { it.code to aciToRgb(it.aci) }
            MapUiState(p.name, p.crs, pts.map { MapPoint(it.name, it.e, it.n, it.code, it.line, it.closesLine, col[it.code] ?: 0xFFAC7417) }, st)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())
}
