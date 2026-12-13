package com.surveyx.gnss3.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.designsystem.MainActionBar
import com.surveyx.gnss3.designsystem.QuietButton
import com.surveyx.gnss3.designsystem.SxIcons
import com.surveyx.gnss3.designsystem.TaskCard

/** The guided first start: what the user has chosen so far */
data class FirstStartState(val step: Int = 0, val name: String = "", val zone: Int? = null, val hemisphere: String = "N", val source: String = "phone") {
    val crs get() = zone?.let { "UTM $it$hemisphere" }
}

/** Three short steps, each one question; Skip at any time */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FirstStartScreen(state: FirstStartState, onChange: (FirstStartState) -> Unit, onNext: () -> Unit, onBack: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Step ${state.step + 1} of 3", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            QuietButton("Skip", onSkip)
        }
        LinearProgressIndicator(progress = { (state.step + 1) / 3f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp)) {
            when (state.step) {
                0 -> {
                    Text("Welcome to SurveyX GNSS", style = MaterialTheme.typography.headlineMedium)
                    Text("Three quick questions and you are ready. You can change everything later in Settings.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
                    Text("What is your first job called?", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(state.name, { onChange(state.copy(name = it.take(60))) }, placeholder = { Text("e.g. Canal road") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
                1 -> {
                    Text("Which coordinate system?", style = MaterialTheme.typography.headlineMedium)
                    Text("WGS 84 / UTM. Pakistan is mostly zone 42 or 43 north; the Gulf 38 to 40 north. Not sure? Choose later: the app will suggest the zone from your position.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("N" to "North", "S" to "South").forEachIndexed { i, (k, l) -> SegmentedButton(state.hemisphere == k, { onChange(state.copy(hemisphere = k)) }, SegmentedButtonDefaults.itemShape(i, 2), Modifier.heightIn(min = 48.dp)) { Text(l) } }
                    }
                    FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (z in listOf(38, 39, 40, 41, 42, 43, 44)) FilterChip(state.zone == z, { onChange(state.copy(zone = if (state.zone == z) null else z)) }, label = { Text("Zone $z") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    Text("Other zones and national grids are in Settings.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                }
                else -> {
                    Text("Where does the position come from?", style = MaterialTheme.typography.headlineMedium)
                    Text("You can switch at any time.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                    TaskCard(SxIcons.Survey, "This phone's GPS", "A few metres. Fine to find a site and try the app.", { onChange(state.copy(source = "phone")) }, emphasis = state.source == "phone")
                    Spacer(Modifier.height(10.dp))
                    TaskCard(SxIcons.Receiver, "An RTK receiver", "Centimetres, over Bluetooth or USB, with NTRIP corrections.", { onChange(state.copy(source = "receiver")) }, emphasis = state.source == "receiver")
                }
            }
        }
        MainActionBar(if (state.step < 2) "Next" else "Start surveying", onNext, secondary = if (state.step > 0) ({ QuietButton("Back", onBack) }) else null,
            hint = if (state.step == 1 && state.zone == null) "No zone chosen: you can choose it later." else null)
    }
}
