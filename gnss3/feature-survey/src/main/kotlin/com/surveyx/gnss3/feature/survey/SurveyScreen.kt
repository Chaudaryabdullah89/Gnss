package com.surveyx.gnss3.feature.survey

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.designsystem.EmptyState
import com.surveyx.gnss3.designsystem.LocalSizes
import com.surveyx.gnss3.designsystem.MainActionBar
import com.surveyx.gnss3.designsystem.ModeChips
import com.surveyx.gnss3.designsystem.ScreenHeader
import com.surveyx.gnss3.designsystem.SectionTitle
import com.surveyx.gnss3.designsystem.StatusChip
import com.surveyx.gnss3.designsystem.SxIcons
import com.surveyx.gnss3.designsystem.ValueTile
import com.surveyx.gnss3.model.PositionStatus

data class CodeChip(val code: String, val name: String, val isLine: Boolean, val rgb: Long)

enum class SurveyMode(val label: String) { POINTS("Points"), LONG("Long section"), CROSS("Cross section"), FORMATION("Formation check") }

data class SurveyUiState(
    val projectName: String = "",
    val mode: SurveyMode = SurveyMode.POINTS,
    val codes: List<CodeChip> = emptyList(),
    val selectedCode: String? = null,
    val nextName: String = "P001",
    val points: Int = 0,
    val e: Double? = null, val n: Double? = null, val z: Double? = null,
    val status: PositionStatus = PositionStatus(),
    val hasRoad: Boolean = false,
) { val canRecord get() = e != null && n != null }

private fun f3(v: Double?) = v?.let { "%.3f".format(it) } ?: "—"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurveyScreen(state: SurveyUiState, onMode: (SurveyMode) -> Unit, onCode: (String?) -> Unit, onRecord: () -> Unit, onStatus: () -> Unit, onSetUpRoad: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ScreenHeader("Survey", state.projectName) { StatusChip(state.status, onStatus) }
            ModeChips(SurveyMode.entries.map { it.label }, state.mode.ordinal, { onMode(SurveyMode.entries[it]) })
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ValueTile("Easting", f3(state.e), Modifier.weight(1f)); ValueTile("Northing", f3(state.n), Modifier.weight(1f)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ValueTile("Level", f3(state.z), Modifier.weight(1f))
                    ValueTile("Accuracy", state.status.accuracyM?.let { com.surveyx.gnss3.model.PositionStatus.formatAccuracy(it) } ?: "—", Modifier.weight(1f))
                }
            }
            if (state.mode != SurveyMode.POINTS && !state.hasRoad) {
                EmptyState(SxIcons.Road, when (state.mode) { SurveyMode.LONG -> "Long section"; SurveyMode.CROSS -> "Cross sections"; else -> "Formation check" },
                    when (state.mode) {
                        SurveyMode.LONG -> "Walk the centreline and record ground levels every 20 m. The road's alignment tells you where the next chainage is."
                        SurveyMode.CROSS -> "Walk across the road at each chainage and record every change of slope. Areas and volumes are worked out for you."
                        else -> "Stand on the formation and record. Each point is checked against the design level, within your tolerance."
                    }, action = "Set up the road", onAction = onSetUpRoad)
            } else {
                SectionTitle("What are you measuring?")
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.codes.forEach { c -> CodeButton(c, c.code == state.selectedCode) { onCode(if (c.code == state.selectedCode) null else c.code) } }
                }
                val sel = state.codes.firstOrNull { it.code == state.selectedCode }
                Text(
                    when { sel == null -> "No code: the point is recorded on its own."; sel.isLine -> "${sel.name}: points join into a line as you record."; else -> "${sel.name}: each point stands on its own." },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
        }
        MainActionBar("Record ${state.nextName}", onRecord, enabled = state.canRecord,
            hint = if (state.canRecord) null else "No position yet: tap the status at the top to see how to get one.")
    }
}

@Composable
private fun CodeButton(c: CodeChip, on: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = CircleShape, color = if (on) cs.primary else cs.surface, border = if (on) null else BorderStroke(1.dp, cs.outline),
        modifier = Modifier.heightIn(min = LocalSizes.current.touch - 6.dp).semantics { contentDescription = "${c.name}, code ${c.code}" + if (on) ", selected" else "" }) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(vertical = 15.dp).size(10.dp).clip(if (c.isLine) CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(Color(c.rgb)))
            Spacer(Modifier.width(8.dp))
            Text(c.code, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurface)
        }
    }
}
