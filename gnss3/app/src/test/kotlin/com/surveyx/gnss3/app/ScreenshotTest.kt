package com.surveyx.gnss3.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.surveyx.gnss3.designsystem.Appearance
import com.surveyx.gnss3.designsystem.SurveyXTheme
import com.surveyx.gnss3.feature.home.HomeScreen
import com.surveyx.gnss3.feature.home.HomeUiState
import com.surveyx.gnss3.feature.home.ProjectItem
import com.surveyx.gnss3.feature.map.MapPoint
import com.surveyx.gnss3.feature.map.MapScreen
import com.surveyx.gnss3.feature.map.MapUiState
import com.surveyx.gnss3.feature.settings.SettingsScreen
import com.surveyx.gnss3.feature.settings.SettingsUiState
import com.surveyx.gnss3.feature.stake.StakeMode
import com.surveyx.gnss3.feature.stake.StakeScreen
import com.surveyx.gnss3.feature.stake.StakeUiState
import com.surveyx.gnss3.feature.stake.TargetRow
import com.surveyx.gnss3.feature.survey.CodeChip
import com.surveyx.gnss3.feature.survey.SurveyMode
import com.surveyx.gnss3.feature.survey.SurveyScreen
import com.surveyx.gnss3.feature.survey.SurveyUiState
import com.surveyx.gnss3.model.DEFAULT_CODES
import com.surveyx.gnss3.model.FixQuality
import com.surveyx.gnss3.model.PositionStatus
import com.surveyx.gnss3.model.aciToRgb
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every main screen, light and dark, at a phone's size: the pictures in gnss3/app/screenshots */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private val codes = DEFAULT_CODES.map { CodeChip(it.code, it.name, it.isLine, aciToRgb(it.aci)) }
    private val rtk = PositionStatus(FixQuality.RTK_FIX, 0.012, 21, 1.0)
    private val pts = listOf(
        MapPoint("P001", 0.0, 0.0, "CL", "CL#1", false, aciToRgb(1)), MapPoint("P002", 2.0, 20.0, "CL", "CL#1", false, aciToRgb(1)), MapPoint("P003", 8.0, 39.0, "CL", "CL#1", false, aciToRgb(1)),
        MapPoint("P004", -3.6, 0.3, "EP-L", "EP-L#1", false, aciToRgb(2)), MapPoint("P005", -1.7, 20.4, "EP-L", "EP-L#1", false, aciToRgb(2)), MapPoint("P006", 4.4, 39.6, "EP-L", "EP-L#1", false, aciToRgb(2)),
        MapPoint("P007", 3.6, -0.3, "EP-R", "EP-R#1", false, aciToRgb(2)), MapPoint("P008", 5.7, 19.6, "EP-R", "EP-R#1", false, aciToRgb(2)), MapPoint("P009", 11.6, 38.4, "EP-R", "EP-R#1", false, aciToRgb(2)),
        MapPoint("P010", 14.0, 10.0, "TBM", null, false, aciToRgb(1)),
    )

    private fun shot(name: String, dark: Boolean = false, glove: Boolean = false, content: @Composable () -> Unit) {
        rule.setContent { SurveyXTheme(if (dark) Appearance.DARK else Appearance.LIGHT, glove) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() } } }
        rule.onRoot().captureRoboImage("screenshots/$name.png")
    }

    @Test fun home() = shot("home") { MainShell(Tab.HOME, {}) { HomeScreen(HomeUiState("Canal road, phase 1", "UTM 43N", 128, 14, rtk, listOf(ProjectItem(1, "Canal road, phase 1", "UTM 43N"))), {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun homeDark() = shot("home-dark", dark = true) { MainShell(Tab.HOME, {}) { HomeScreen(HomeUiState("Canal road, phase 1", "UTM 43N", 128, 14, rtk), {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun homeNew() = shot("home-first-project") { MainShell(Tab.HOME, {}) { HomeScreen(HomeUiState("My first project", null, 0, 0, PositionStatus()), {}, {}, {}, {}, {}, {}, {}) } }
    @Test fun survey() = shot("survey") { MainShell(Tab.SURVEY, {}) { SurveyScreen(SurveyUiState("Canal road, phase 1", SurveyMode.POINTS, codes, "EP-L", "P129", 128, 439112.027, 3487455.809, 201.008, rtk), {}, {}, {}, {}, {}) } }
    @Test fun surveyNoPosition() = shot("survey-no-position") { MainShell(Tab.SURVEY, {}) { SurveyScreen(SurveyUiState("My first project", SurveyMode.POINTS, codes, "CL", "P001", 0), {}, {}, {}, {}, {}) } }
    @Test fun surveyGlove() = shot("survey-glove", glove = true) { MainShell(Tab.SURVEY, {}) { SurveyScreen(SurveyUiState("Canal road, phase 1", SurveyMode.POINTS, codes, "CL", "P129", 128, 439112.027, 3487455.809, 201.008, rtk), {}, {}, {}, {}, {}) } }
    @Test fun surveyLong() = shot("survey-long-section") { MainShell(Tab.SURVEY, {}) { SurveyScreen(SurveyUiState("Canal road, phase 1", SurveyMode.LONG, codes, "CL", "P129", 128, status = rtk), {}, {}, {}, {}, {}) } }
    @Test fun map() = shot("map") { MainShell(Tab.MAP, {}) { MapScreen(MapUiState("Canal road, phase 1", "UTM 43N", pts, rtk), {}, {}) } }
    @Test fun mapDark() = shot("map-dark", dark = true) { MainShell(Tab.MAP, {}) { MapScreen(MapUiState("Canal road, phase 1", "UTM 43N", pts, rtk), {}, {}) } }
    @Test fun stake() = shot("stake") { MainShell(Tab.STAKE, {}) { StakeScreen(StakeUiState("Canal road, phase 1", StakeMode.POINT, listOf(TargetRow(1, "PA1", 439142.0, 3487466.0, 201.0), TargetRow(2, "PA2", 439147.0, 3487466.0, 201.0), TargetRow(3, "C1-IN", 439106.204, 3487507.553, 199.5)), rtk), {}, {}, {}, {}) } }
    @Test fun stakeEmpty() = shot("stake-empty") { MainShell(Tab.STAKE, {}) { StakeScreen(StakeUiState("My first project", StakeMode.POINT, emptyList(), PositionStatus()), {}, {}, {}, {}) } }
    @Test fun settings() = shot("settings") { MainShell(Tab.HOME, {}) { SettingsScreen(SettingsUiState("Canal road, phase 1", "UTM 43N", 12, "system", false, "receiver", "3.0.0-preview.1"), {}, {}, {}, {}, {}, {}) } }
    @Test fun firstStart1() = shot("first-start-1") { FirstStartScreen(FirstStartState(0, "Canal road"), {}, {}, {}, {}) }
    @Test fun firstStart2() = shot("first-start-2") { FirstStartScreen(FirstStartState(1, "Canal road", 43, "N"), {}, {}, {}, {}) }
    @Test fun firstStart3() = shot("first-start-3", dark = true) { FirstStartScreen(FirstStartState(2, "Canal road", 43, "N", "receiver"), {}, {}, {}, {}) }
}
