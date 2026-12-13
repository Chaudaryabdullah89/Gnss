package com.surveyx.gnss3.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.designsystem.ListRow
import com.surveyx.gnss3.designsystem.PrimaryButton
import com.surveyx.gnss3.designsystem.QuietButton
import com.surveyx.gnss3.designsystem.SectionTitle
import com.surveyx.gnss3.designsystem.StatusChip
import com.surveyx.gnss3.designsystem.SxCard
import com.surveyx.gnss3.designsystem.SxIcons
import com.surveyx.gnss3.designsystem.TaskCard
import com.surveyx.gnss3.model.PositionStatus

data class ProjectItem(val id: Long, val name: String, val crs: String?)

data class HomeUiState(
    val projectName: String = "",
    val crs: String? = null,
    val points: Int = 0,
    val targets: Int = 0,
    val status: PositionStatus = PositionStatus(),
    val projects: List<ProjectItem> = emptyList(),
)

/** Home starts from the task: what to do next, one tap away */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onContinueSurvey: () -> Unit, onStake: () -> Unit, onCheckLevels: () -> Unit,
    onNewProject: (String) -> Unit, onOpenProject: (Long) -> Unit,
    onSettings: () -> Unit, onStatus: () -> Unit,
) {
    var newOpen by rememberSaveable { mutableStateOf(false) }
    var listOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusChip(state.status, onStatus)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSettings, modifier = Modifier.padding(4.dp)) { Icon(SxIcons.Settings, contentDescription = "Settings") }
        }
        SxCard(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), onClick = { listOpen = true }) {
            Text("Project", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(state.projectName.ifEmpty { "No project" }, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(listOf(state.crs ?: "Coordinate system not set", "${state.points} point${if (state.points == 1) "" else "s"}", "${state.targets} target${if (state.targets == 1) "" else "s"}").joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("Switch project ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        SectionTitle("What do you want to do?")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TaskCard(SxIcons.Survey, "Survey points", if (state.points == 0) "Record points with codes: centreline, edges, levels" else "Carry on · ${state.points} points so far", onContinueSurvey, emphasis = true)
            TaskCard(SxIcons.Stake, "Set out", if (state.targets == 0) "Stake points, chainages, lines and structures" else "Next target · ${state.targets} in the list", onStake)
            TaskCard(SxIcons.Level, "Check road levels", "Long section, cross sections and formation checks", onCheckLevels)
            TaskCard(SxIcons.Plus, "New project", "A new job with its own points and settings", { newOpen = true })
        }
    }
    if (newOpen) NewProjectDialog(onDismiss = { newOpen = false }, onCreate = { onNewProject(it); newOpen = false })
    if (listOpen) ModalBottomSheet(onDismissRequest = { listOpen = false }, containerColor = MaterialTheme.colorScheme.surface) {
        Text("Your projects", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            items(state.projects, key = { it.id }) { p -> ListRow(p.name + if (p.name == state.projectName) "  ✓" else "", p.crs ?: "Coordinate system not set", { onOpenProject(p.id); listOpen = false }, SxIcons.Folder) }
            item { Row(Modifier.padding(16.dp)) { PrimaryButton("New project", { listOpen = false; newOpen = true }, Modifier.fillMaxWidth()) } }
        }
    }
}

@Composable
fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New project") },
        text = { OutlinedTextField(name, { name = it.take(60) }, label = { Text("Name, e.g. Canal road") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { PrimaryButton("Create", { onCreate(name) }, enabled = name.isNotBlank()) },
        dismissButton = { QuietButton("Cancel", onDismiss) })
}
