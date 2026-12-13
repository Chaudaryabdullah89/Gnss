package com.surveyx.gnss3.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import com.surveyx.gnss3.designsystem.ExplainSheet
import com.surveyx.gnss3.designsystem.ListRow
import com.surveyx.gnss3.designsystem.PrimaryButton
import com.surveyx.gnss3.designsystem.QuietButton
import com.surveyx.gnss3.designsystem.SectionTitle
import com.surveyx.gnss3.designsystem.SxCard
import com.surveyx.gnss3.designsystem.SxIcons

data class SettingsUiState(
    val projectName: String = "", val crs: String? = null, val codes: Int = 0,
    val appearance: String = "system", val gloveMode: Boolean = false, val positionSource: String = "phone", val version: String = "",
)

/** Everything that is set once: one list, each row says what it is and what it is now */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: SettingsUiState, onBack: () -> Unit, onRename: (String) -> Unit, onCrs: () -> Unit, onAppearance: (String) -> Unit, onGlove: (Boolean) -> Unit, onFirstStart: () -> Unit) {
    var rename by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(Modifier.padding(start = 4.dp, top = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(SxIcons.Back, contentDescription = "Back") }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }
        SectionTitle("This project")
        SxCard(Modifier.padding(horizontal = 16.dp), padding = 4.dp) {
            ListRow("Project name", state.projectName, { rename = true }, SxIcons.Folder)
            ListRow("Coordinate system", state.crs ?: "Not set: choose before surveying", onCrs, SxIcons.Globe)
            ListRow("Codes", "${state.codes} codes: centreline, edges, levels…", { sheet = "codes" }, SxIcons.Codes)
        }
        SectionTitle("Position")
        SxCard(Modifier.padding(horizontal = 16.dp), padding = 4.dp) {
            ListRow("Receiver and corrections", if (state.positionSource == "receiver") "RTK receiver over Bluetooth or USB" else "Phone GPS (a few metres)", { sheet = "receiver" }, SxIcons.Receiver)
        }
        SectionTitle("Screen")
        SxCard(Modifier.padding(horizontal = 16.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                listOf("system" to "Automatic", "light" to "Light", "dark" to "Dark").forEachIndexed { i, (k, label) ->
                    SegmentedButton(selected = state.appearance == k, onClick = { onAppearance(k) }, shape = SegmentedButtonDefaults.itemShape(i, 3), modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Glove mode", style = MaterialTheme.typography.titleMedium)
                    Text("Even bigger buttons, for gloves and cold hands", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.gloveMode, onCheckedChange = onGlove)
            }
        }
        SectionTitle("Help")
        SxCard(Modifier.padding(horizontal = 16.dp), padding = 4.dp) {
            ListRow("Guided start again", "Project, coordinate system and position source, step by step", onFirstStart, SxIcons.Info)
            ListRow("About", "SurveyX GNSS Pro ${state.version}", { sheet = "about" }, SxIcons.Info)
        }
    }
    if (rename) {
        var name by remember { mutableStateOf(state.projectName) }
        AlertDialog(onDismissRequest = { rename = false }, title = { Text("Project name") },
            text = { OutlinedTextField(name, { name = it.take(60) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { PrimaryButton("Save", { onRename(name); rename = false }, enabled = name.isNotBlank()) }, dismissButton = { QuietButton("Cancel", { rename = false }) })
    }
    when (sheet) {
        "receiver" -> ExplainSheet("Receiver and corrections", "Connecting an RTK receiver over Bluetooth or USB, and NTRIP corrections with automatic reconnect, come in the next update of this preview. Until then there is no live position.", { sheet = null })
        "codes" -> ExplainSheet("Codes", "Line codes (centreline, edges, shoulders) join their points into lines; point codes stay as points. Adding and editing codes comes with recording in a later update.", { sheet = null })
        "about" -> ExplainSheet("SurveyX GNSS Pro ${state.version}", "A preview of the rebuilt app, by SurveyX Digital. Check against independent control before using it for real work.", { sheet = null })
    }
}
