package com.surveyx.gnss.v3
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.ui.*
import org.junit.Rule
import org.junit.Test
class ShellTest {
    @get:Rule val compose=createComposeRule()
    @Test fun navigationAndSettings() {
        compose.setContent {
            var appearance by remember { mutableStateOf(Appearance.DARK) }
            SurveyTheme(appearance) { SurveyShell(appearance,PositionStatus(),{appearance=it}) }
        }
        compose.onNodeWithText("Field dashboard").assertIsDisplayed()
        compose.onNodeWithText("GNSS engine not connected").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("tab-MAP").performClick()
        compose.onNodeWithText("Survey map").assertIsDisplayed()
        compose.onNodeWithTag("tab-PROJECTS").performClick()
        compose.onNodeWithText("Project workspace").assertIsDisplayed()
        compose.onNodeWithTag("workspace-search").performTextInput("Coordinate")
        compose.onNodeWithTag("workspace-CRS").performScrollTo().performClick()
        compose.onNodeWithText("Coordinate reference").assertIsDisplayed()
        compose.onNodeWithTag("workspace-action").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Appearance").assertIsDisplayed()
        compose.onNodeWithTag("theme-LIGHT").performClick().assertIsSelected()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithTag("tab-HOME").performClick()
        compose.onNodeWithText("Field dashboard").assertIsDisplayed()
    }
    @Test fun onboardingCanBeDismissed() {
        compose.setContent {
            var intro by remember {mutableStateOf(true)}
            SurveyTheme(Appearance.SUNLIGHT) {SurveyShell(Appearance.SUNLIGHT,PositionStatus(),{},intro,{intro=false})}
        }
        compose.onNodeWithText("Welcome to SurveyX").assertIsDisplayed()
        compose.onNodeWithText("Explore app").performClick()
        compose.onNodeWithText("Field dashboard").assertIsDisplayed()
    }
}
