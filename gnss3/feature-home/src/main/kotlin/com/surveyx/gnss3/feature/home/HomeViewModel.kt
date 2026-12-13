package com.surveyx.gnss3.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.PositionSource
import com.surveyx.gnss3.data.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(private val repo: ProjectRepository, position: PositionSource) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(repo.summary, repo.projects, position.status) { s, all, st ->
        HomeUiState(s?.project?.name ?: "", s?.project?.crs, s?.points ?: 0, s?.targets ?: 0, st, all.map { ProjectItem(it.id, it.name, it.crs) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun newProject(name: String) = viewModelScope.launch { repo.create(name) }
    fun open(id: Long) = viewModelScope.launch { repo.open(id) }
}
