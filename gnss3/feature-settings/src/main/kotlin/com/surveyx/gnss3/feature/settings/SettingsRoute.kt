package com.surveyx.gnss3.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(version: String, onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var crs by rememberSaveable { mutableStateOf(false) }
    SettingsScreen(state.copy(version = version), onBack, vm::rename, { crs = true }, vm::setAppearance, vm::setGlove, vm::redoFirstStart)
    if (crs) UtmPicker(current = state.crs, onDismiss = { crs = false }, onPick = { vm.setCrs(it); crs = false })
}
