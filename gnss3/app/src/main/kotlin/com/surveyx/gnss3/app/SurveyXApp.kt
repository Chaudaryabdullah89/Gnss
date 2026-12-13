package com.surveyx.gnss3.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.surveyx.gnss3.designsystem.Appearance
import com.surveyx.gnss3.designsystem.ExplainSheet
import com.surveyx.gnss3.designsystem.SurveyXTheme
import com.surveyx.gnss3.feature.home.HomeRoute
import com.surveyx.gnss3.feature.map.MapRoute
import com.surveyx.gnss3.feature.settings.SettingsRoute
import com.surveyx.gnss3.feature.stake.StakeRoute
import com.surveyx.gnss3.feature.survey.SurveyMode
import com.surveyx.gnss3.feature.survey.SurveyRoute

@Composable
fun SurveyXApp(vm: AppViewModel = hiltViewModel()) {
    val app by vm.app.collectAsStateWithLifecycle()
    val s = app
    SurveyXTheme(appearance = when (s?.appearance) { "light" -> Appearance.LIGHT; "dark" -> Appearance.DARK; else -> Appearance.SYSTEM }, gloveMode = s?.gloveMode == true) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                s == null -> Unit
                !s.firstStartDone -> {
                    var fs by rememberSaveable(stateSaver = FirstStartSaver) { mutableStateOf(FirstStartState()) }
                    BackHandler(fs.step > 0) { fs = fs.copy(step = fs.step - 1) }
                    FirstStartScreen(fs, { fs = it }, { if (fs.step < 2) fs = fs.copy(step = fs.step + 1) else vm.finishFirstStart(fs.name, fs.crs, fs.source) }, { fs = fs.copy(step = fs.step - 1) }, vm::skipFirstStart)
                }
                else -> MainApp(vm, Tab.entries.firstOrNull { it.route == s.lastTab }?.route ?: "home")
            }
        }
    }
}

@Composable
private fun MainApp(vm: AppViewModel, start: String) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val status by vm.status.collectAsStateWithLifecycle()
    var explain by rememberSaveable { mutableStateOf(false) }
    val route = entry?.destination?.route
    val tab = Tab.of(route) ?: Tab.HOME
    val showStatus = { explain = true }
    MainShell(tab, onTab = { t -> nav.goTab(t.route); vm.rememberTab(t.route) }) {
        NavHost(nav, startDestination = if (start == "survey") "survey?mode={mode}" else start) {
            composable("home") { HomeRoute(onContinueSurvey = { nav.goTab("survey") }, onStake = { nav.goTab("stake") }, onCheckLevels = { nav.goTab("survey?mode=LONG") }, onSettings = { nav.navigate("settings") }, onStatus = showStatus) }
            composable("survey?mode={mode}", arguments = listOf(navArgument("mode") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                SurveyRoute(startMode = e.arguments?.getString("mode")?.let { m -> SurveyMode.entries.firstOrNull { it.name == m } }, onStatus = showStatus, onSetUpRoad = { nav.navigate("settings") })
            }
            composable("map") { MapRoute(onStatus = showStatus, onSurvey = { nav.goTab("survey") }) }
            composable("stake") { StakeRoute(onStatus = showStatus, onAddTargets = {}) }
            composable("settings") { SettingsRoute(version = BuildConfig.VERSION_NAME, onBack = { nav.popBackStack() }) }
        }
    }
    if (explain) ExplainSheet(status.chipText(), status.explanation(), { explain = false }, action = "Receiver and corrections", onAction = { explain = false; nav.navigate("settings") })
}

/** Switch tabs the way people expect: one copy of each tab, its scroll and state kept */
private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.startDestinationId) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private val FirstStartSaver = androidx.compose.runtime.saveable.listSaver<FirstStartState, Any?>(
    save = { listOf(it.step, it.name, it.zone, it.hemisphere, it.source) },
    restore = { FirstStartState(it[0] as Int, it[1] as String, it[2] as Int?, it[3] as String, it[4] as String) },
)
