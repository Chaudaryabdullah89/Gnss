package com.surveyx.gnss3.app

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.surveyx.gnss3.designsystem.SurveyXTheme
import com.surveyx.gnss3.feature.survey.CodeChip
import com.surveyx.gnss3.feature.survey.SurveyMode
import com.surveyx.gnss3.feature.survey.SurveyScreen
import com.surveyx.gnss3.feature.survey.SurveyUiState
import com.surveyx.gnss3.model.FixQuality
import com.surveyx.gnss3.model.PositionStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The rules from docs/GNSS-3-PLAN.md that a test can check: four tabs, one tap each; Record only with a position, and it says why */
@RunWith(RobolectricTestRunner::class)
class NavigationTest {
    @get:Rule val rule = createComposeRule()

    @Test fun fourTabsOneTapEach() {
        rule.setContent { SurveyXTheme { var t by remember { mutableStateOf(Tab.HOME) }; MainShell(t, { t = it }) { Text("on ${t.label}") } } }
        assertEquals(4, Tab.entries.size)
        for (t in listOf("Survey", "Map", "Stake", "Home")) { rule.onNodeWithText(t).performClick(); rule.onNodeWithText("on $t").assertIsDisplayed() }
    }

    @Test fun recordNeedsAPositionAndSaysWhy() {
        var recorded = 0
        var state by mutableStateOf(SurveyUiState("Job", SurveyMode.POINTS, listOf(CodeChip("CL", "Road centreline", true, 0xFFE5484D)), "CL", "P001"))
        rule.setContent { SurveyXTheme { SurveyScreen(state, {}, {}, { recorded++ }, {}, {}) } }
        rule.onNodeWithText("Record P001").assertIsNotEnabled()
        rule.onNodeWithText("No position yet", substring = true).assertIsDisplayed()
        state = state.copy(e = 1.0, n = 2.0, z = 3.0, status = PositionStatus(FixQuality.RTK_FIX, 0.01))
        rule.onNodeWithText("Record P001").assertIsEnabled().performClick()
        assertEquals(1, recorded)
        rule.onNodeWithContentDescription("Road centreline, code CL, selected").assertIsDisplayed()
    }

    @Test fun firstStartStepsAndSkip() {
        var skipped = false
        var s by mutableStateOf(FirstStartState())
        rule.setContent { SurveyXTheme { FirstStartScreen(s, { s = it }, { s = s.copy(step = s.step + 1) }, { s = s.copy(step = s.step - 1) }, { skipped = true }) } }
        rule.onNodeWithText("Step 1 of 3").assertIsDisplayed()
        rule.onNodeWithText("Next").performClick(); rule.onNodeWithText("Which coordinate system?").assertIsDisplayed()
        rule.onNodeWithText("Zone 43").performScrollTo().performClick(); assertEquals("UTM 43N", s.crs)
        rule.onNodeWithText("Back").performClick(); rule.onNodeWithText("Step 1 of 3").assertIsDisplayed()
        rule.onNodeWithText("Skip").performClick(); assertEquals(true, skipped)
    }
}
