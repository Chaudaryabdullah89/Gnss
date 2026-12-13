package com.surveyx.gnss3.feature.survey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.surveyx.gnss3.data.PositionSource
import com.surveyx.gnss3.data.ProjectRepository
import com.surveyx.gnss3.model.aciToRgb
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
class SurveyViewModel @Inject constructor(repo: ProjectRepository, position: PositionSource) : ViewModel() {
    private val mode = MutableStateFlow(SurveyMode.POINTS)
    private val code = MutableStateFlow<String?>("CL")
    private val codes = repo.current.flatMapLatest { p -> if (p == null) flowOf(emptyList()) else repo.codes(p.id) }
    private val names = repo.current.flatMapLatest { p -> if (p == null) flowOf(emptyList()) else repo.points(p.id) }

    val state: StateFlow<SurveyUiState> = combine(combine(repo.current, codes, names) { p, c, pts -> Triple(p, c, pts) }, mode, code, position.position, position.status) { (p, c, pts), m, sel, pos, st ->
        var k = pts.size + 1
        val used = pts.map { it.name }.toSet()
        while ("P%03d".format(k) in used) k++
        SurveyUiState(p?.name ?: "", m, c.map { CodeChip(it.code, it.name, it.isLine, aciToRgb(it.aci)) }, sel, "P%03d".format(k), pts.size, pos?.e, pos?.n, pos?.z, st)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SurveyUiState())

    fun setMode(m: SurveyMode) { mode.value = m }
    fun setCode(c: String?) { code.value = c }
    /** Recording arrives with the GNSS engine (R2); the button is off until there is a position */
    fun record() {}
}
