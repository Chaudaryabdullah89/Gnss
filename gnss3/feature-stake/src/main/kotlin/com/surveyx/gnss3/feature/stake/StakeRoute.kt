package com.surveyx.gnss3.feature.stake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun StakeRoute(onStatus: () -> Unit, onAddTargets: () -> Unit, vm: StakeViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    StakeScreen(state, vm::setMode, onStatus, onAddTargets, onPick = {})
}
