package com.surveyx.gnss3.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** WGS 84 / UTM: pick the zone and hemisphere. The full list of 5,800+ systems (and the zone suggested from your position) come with R1–R2. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UtmPicker(current: String?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val m = current?.let { Regex("UTM (\\d+)([NS])").find(it) }
    var hem by rememberSaveable { mutableStateOf(m?.groupValues?.get(2) ?: "N") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text("Coordinate system", style = MaterialTheme.typography.titleLarge)
            Text("WGS 84 / UTM. Pakistan is mostly zones 42 and 43 north; the Gulf 38–40 north.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("N" to "North", "S" to "South").forEachIndexed { i, (k, l) -> SegmentedButton(hem == k, { hem = k }, SegmentedButtonDefaults.itemShape(i, 2), Modifier.heightIn(min = 48.dp)) { Text("$l hemisphere") } }
            }
            FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (z in 1..60) { val label = "UTM $z$hem"; FilterChip(selected = current == label, onClick = { onPick(label) }, label = { Text("$z") }, modifier = Modifier.heightIn(min = 44.dp)) }
            }
            Row {}
        }
    }
}
