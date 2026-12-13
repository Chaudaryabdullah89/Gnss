package com.surveyx.gnss3.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeRoute(onContinueSurvey: () -> Unit, onStake: () -> Unit, onCheckLevels: () -> Unit, onSettings: () -> Unit, onStatus: () -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    HomeScreen(state, onContinueSurvey, onStake, onCheckLevels, vm::newProject, vm::open, onSettings, onStatus)
}
