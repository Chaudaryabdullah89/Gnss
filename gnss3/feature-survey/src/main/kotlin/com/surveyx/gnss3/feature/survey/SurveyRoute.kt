package com.surveyx.gnss3.feature.survey

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SurveyRoute(startMode: SurveyMode?, onStatus: () -> Unit, onSetUpRoad: () -> Unit, vm: SurveyViewModel = hiltViewModel()) {
    LaunchedEffect(startMode) { if (startMode != null) vm.setMode(startMode) }
    val state by vm.state.collectAsStateWithLifecycle()
    SurveyScreen(state, vm::setMode, vm::setCode, vm::record, onStatus, onSetUpRoad)
}
