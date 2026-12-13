package com.surveyx.gnss3.feature.stake

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.designsystem.EmptyState
import com.surveyx.gnss3.designsystem.ListRow
import com.surveyx.gnss3.designsystem.MainActionBar
import com.surveyx.gnss3.designsystem.ModeChips
import com.surveyx.gnss3.designsystem.ScreenHeader
import com.surveyx.gnss3.designsystem.SectionTitle
import com.surveyx.gnss3.designsystem.StatusChip
import com.surveyx.gnss3.designsystem.SxIcons
import com.surveyx.gnss3.model.PositionStatus

enum class StakeMode(val label: String, val help: String) {
    POINT("Point", "Pick a target from your list, an imported file or the drawing, and walk to it."),
    CHAINAGE("Chainage", "Type a chainage and offset on the road; you are guided to it with its design level."),
    LINE("Line", "Pick two points and stake along the line between them, at any distance and offset."),
    STRUCTURE("Structure", "Pier grids, abutments and culverts across the road, at a skew if needed."),
}

data class TargetRow(val id: Long, val name: String, val e: Double, val n: Double, val z: Double?)
data class StakeUiState(val projectName: String = "", val mode: StakeMode = StakeMode.POINT, val targets: List<TargetRow> = emptyList(), val status: PositionStatus = PositionStatus())

@Composable
fun StakeScreen(state: StakeUiState, onMode: (StakeMode) -> Unit, onStatus: () -> Unit, onAddTargets: () -> Unit, onPick: (Long) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Stake", state.projectName) { StatusChip(state.status, onStatus) }
        ModeChips(StakeMode.entries.map { it.label }, state.mode.ordinal, { onMode(StakeMode.entries[it]) })
        Text(state.mode.help, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        Column(Modifier.weight(1f)) {
            if (state.mode == StakeMode.POINT && state.targets.isNotEmpty()) {
                SectionTitle("Targets (${state.targets.size})")
                LazyColumn { items(state.targets, key = { it.id }) { t -> ListRow(t.name, "E %.3f  N %.3f".format(t.e, t.n) + (t.z?.let { "  ·  %.3f".format(it) } ?: ""), { onPick(t.id) }, SxIcons.Stake) } }
            } else EmptyState(SxIcons.Stake, if (state.mode == StakeMode.POINT) "No targets yet" else state.mode.label + " stakeout",
                if (state.mode == StakeMode.POINT) "Add the points to set out: type them, import a design file, or take them from a drawing." else state.mode.help,
                action = "Add targets", onAction = onAddTargets)
        }
        MainActionBar("Stake next target", { state.targets.firstOrNull()?.let { onPick(it.id) } }, enabled = state.targets.isNotEmpty() && state.status.quality.grade != com.surveyx.gnss3.model.FixQuality.Grade.BAD,
            hint = when { state.targets.isEmpty() -> "Add targets to start."; state.status.quality.grade == com.surveyx.gnss3.model.FixQuality.Grade.BAD -> "No position yet: tap the status at the top."; else -> null })
    }
}
