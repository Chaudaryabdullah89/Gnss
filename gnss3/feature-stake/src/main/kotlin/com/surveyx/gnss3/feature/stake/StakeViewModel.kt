package com.surveyx.gnss3.feature.stake

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.PositionSource
import com.surveyx.gnss3.data.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StakeViewModel @Inject constructor(repo: ProjectRepository, position: PositionSource) : ViewModel() {
    private val mode = MutableStateFlow(StakeMode.POINT)
    private val targets = repo.current.flatMapLatest { p -> if (p == null) flowOf(emptyList()) else repo.targets(p.id) }
    val state: StateFlow<StakeUiState> = combine(repo.current, targets, mode, position.status) { p, t, m, st ->
        StakeUiState(p?.name ?: "", m, t.map { TargetRow(it.id, it.name, it.e, it.n, it.z) }, st)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StakeUiState())
    fun setMode(m: StakeMode) { mode.value = m }
}
