package com.surveyx.gnss3.feature.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.designsystem.EmptyState
import com.surveyx.gnss3.designsystem.QuietButton
import com.surveyx.gnss3.designsystem.ScreenHeader
import com.surveyx.gnss3.designsystem.StatusChip
import com.surveyx.gnss3.designsystem.SxIcons
import com.surveyx.gnss3.model.PositionStatus

data class MapPoint(val name: String, val e: Double, val n: Double, val code: String, val line: String?, val closes: Boolean, val rgb: Long)

data class MapUiState(val projectName: String = "", val crs: String? = null, val points: List<MapPoint> = emptyList(), val status: PositionStatus = PositionStatus())

@Composable
fun MapScreen(state: MapUiState, onStatus: () -> Unit, onSurvey: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Map", listOfNotNull(state.projectName.ifEmpty { null }, state.crs).joinToString(" · ")) { StatusChip(state.status, onStatus) }
        if (state.points.isEmpty()) {
            EmptyState(SxIcons.Map, "Your points appear here", "Every point you record is drawn here, with lines joined from their codes. Pinch to zoom, drag to move.", action = "Start surveying", onAction = onSurvey)
            return@Column
        }
        Surface(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 4.dp), shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Plan(state.points)
        }
        Text("${state.points.size} points · north up · pinch to zoom", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
    }
}

/** The survey drawn north up, fitted to the box; pinch and drag to look closer. Double-tap "Fit" puts it back. */
@Composable
private fun Plan(points: List<MapPoint>) {
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val ink = MaterialTheme.colorScheme.onSurface
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Plan of ${points.size} points" }.pointerInput(Unit) {
            detectTransformGestures { _, p, z, _ -> scale = (scale * z).coerceIn(0.2f, 400f); pan += p }
        }) {
            val minE = points.minOf { it.e }; val maxE = points.maxOf { it.e }; val minN = points.minOf { it.n }; val maxN = points.maxOf { it.n }
            val fit = minOf((size.width - 80f) / maxOf(maxE - minE, 1.0).toFloat(), (size.height - 80f) / maxOf(maxN - minN, 1.0).toFloat()) * scale
            val cx = ((minE + maxE) / 2).toFloat(); val cy = ((minN + maxN) / 2).toFloat()
            fun at(e: Double, n: Double) = Offset(size.width / 2 + (e.toFloat() - cx) * fit + pan.x, size.height / 2 - (n.toFloat() - cy) * fit + pan.y)
            points.filter { it.line != null }.groupBy { it.line }.forEach { (_, pts) ->
                if (pts.size < 2) return@forEach
                val path = Path().apply { val s = at(pts[0].e, pts[0].n); moveTo(s.x, s.y); pts.drop(1).forEach { val q = at(it.e, it.n); lineTo(q.x, q.y) }; if (pts.last().closes) close() }
                drawPath(path, Color(pts[0].rgb), style = Stroke(width = 5f))
            }
            points.forEach { p -> val q = at(p.e, p.n); drawCircle(Color.White, 9f, q); drawCircle(Color(p.rgb), 7f, q) }
            drawLine(ink.copy(alpha = .5f), Offset(36f, 70f), Offset(36f, 30f), strokeWidth = 3f)
            drawLine(ink.copy(alpha = .5f), Offset(36f, 30f), Offset(28f, 44f), strokeWidth = 3f); drawLine(ink.copy(alpha = .5f), Offset(36f, 30f), Offset(44f, 44f), strokeWidth = 3f)
        }
        QuietButton("Fit", { scale = 1f; pan = Offset.Zero }, Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
}
