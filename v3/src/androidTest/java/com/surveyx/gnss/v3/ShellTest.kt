package com.surveyx.gnss.v3
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.surveyx.gnss.v3.core.*
import com.surveyx.gnss.v3.ui.*
import org.junit.Rule
import org.junit.Test
class ShellTest {
    @get:Rule val compose = createComposeRule()
    @Test fun navigationAndSettings() {
        compose.setContent { SurveyTheme(Appearance.DARK) { SurveyShell(Appearance.DARK,PositionStatus()) {} } }
        compose.onNodeWithText("Field dashboard").assertIsDisplayed()
        compose.onNodeWithText("GNSS engine not connected").assertIsDisplayed()
        compose.onNodeWithTag("tab-MAP").performClick()
        compose.onNodeWithText("Survey map").assertIsDisplayed()
        compose.onNodeWithTag("tab-PROJECTS").performClick()
        compose.onNodeWithText("Project workspace").assertIsDisplayed()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Appearance").assertIsDisplayed()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithTag("tab-HOME").performClick()
        compose.onNodeWithText("Field dashboard").assertIsDisplayed()
    }
}
