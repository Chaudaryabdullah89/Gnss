package com.surveyx.gnss3.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Line icons drawn for SurveyX (24 × 24, 2 dp stroke), tinted by the Icon that shows them */
object SxIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = block)
    }.build()
    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) { moveTo(cx - r, cy); arcToRelative(r, r, 0f, true, true, 2 * r, 0f); arcToRelative(r, r, 0f, true, true, -2 * r, 0f); close() }

    val Home = icon("home") { moveTo(4f, 11f); lineTo(12f, 4f); lineTo(20f, 11f); moveTo(6f, 9.5f); verticalLineTo(20f); horizontalLineTo(18f); verticalLineTo(9.5f); moveTo(10f, 20f); verticalLineTo(14f); horizontalLineTo(14f); verticalLineTo(20f) }
    val Survey = icon("survey") { circle(12f, 12f, 8f); circle(12f, 12f, 2.5f); moveTo(12f, 2f); verticalLineTo(5f); moveTo(12f, 19f); verticalLineTo(22f); moveTo(2f, 12f); horizontalLineTo(5f); moveTo(19f, 12f); horizontalLineTo(22f) }
    val Map = icon("map") { moveTo(9f, 4f); lineTo(3f, 6f); verticalLineTo(20f); lineTo(9f, 18f); lineTo(15f, 20f); lineTo(21f, 18f); verticalLineTo(4f); lineTo(15f, 6f); close(); moveTo(9f, 4f); verticalLineTo(18f); moveTo(15f, 6f); verticalLineTo(20f) }
    val Stake = icon("stake") { moveTo(12f, 3f); lineTo(15f, 10f); lineTo(12f, 8f); lineTo(9f, 10f); close(); moveTo(12f, 8f); verticalLineTo(21f); moveTo(8f, 21f); horizontalLineTo(16f) }
    val Road = icon("road") { moveTo(9f, 3f); lineTo(6f, 21f); moveTo(15f, 3f); lineTo(18f, 21f); moveTo(12f, 5f); verticalLineTo(7f); moveTo(12f, 11f); verticalLineTo(13f); moveTo(12f, 17f); verticalLineTo(19f) }
    val Receiver = icon("receiver") { moveTo(12f, 21f); verticalLineTo(13f); moveTo(8f, 9f); arcToRelative(5f, 5f, 0f, false, true, 8f, 0f); moveTo(5f, 6f); arcToRelative(9f, 9f, 0f, false, true, 14f, 0f); circle(12f, 12f, 1f) }
    val Globe = icon("globe") { circle(12f, 12f, 9f); moveTo(3f, 12f); horizontalLineTo(21f); moveTo(12f, 3f); arcToRelative(14f, 14f, 0f, false, true, 0f, 18f); moveTo(12f, 3f); arcToRelative(14f, 14f, 0f, false, false, 0f, 18f) }
    val Codes = icon("codes") { moveTo(4f, 6f); horizontalLineTo(13f); moveTo(4f, 12f); horizontalLineTo(20f); moveTo(4f, 18f); horizontalLineTo(10f); circle(17f, 6f, 2f); circle(14f, 18f, 2f) }
    val Folder = icon("folder") { moveTo(3f, 7f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); horizontalLineTo(9f); lineTo(11f, 7f); horizontalLineTo(19f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(17f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close() }
    val Sun = icon("sun") { circle(12f, 12f, 4f); moveTo(12f, 2f); verticalLineTo(4f); moveTo(12f, 20f); verticalLineTo(22f); moveTo(2f, 12f); horizontalLineTo(4f); moveTo(20f, 12f); horizontalLineTo(22f); moveTo(4.9f, 4.9f); lineTo(6.3f, 6.3f); moveTo(17.7f, 17.7f); lineTo(19.1f, 19.1f); moveTo(4.9f, 19.1f); lineTo(6.3f, 17.7f); moveTo(17.7f, 6.3f); lineTo(19.1f, 4.9f) }
    val Info = icon("info") { circle(12f, 12f, 9f); moveTo(12f, 11f); verticalLineTo(17f); moveTo(12f, 7.5f); verticalLineTo(8f) }
    val Settings = icon("settings") {
        circle(12f, 12f, 3f)
        // eight teeth on a ring
        for (k in 0 until 8) { val t = Math.toRadians(k * 45.0); val c = kotlin.math.cos(t).toFloat(); val sn = kotlin.math.sin(t).toFloat(); moveTo(12f + 6.2f * c, 12f + 6.2f * sn); lineTo(12f + 9f * c, 12f + 9f * sn) }
        circle(12f, 12f, 6.2f)
    }
    val Plus = icon("plus") { moveTo(12f, 5f); verticalLineTo(19f); moveTo(5f, 12f); horizontalLineTo(19f) }
    val Chevron = icon("chevron") { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
    val Back = icon("back") { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
    val Check = icon("check") { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
    val Level = icon("level") { moveTo(3f, 17f); horizontalLineTo(21f); moveTo(6f, 17f); verticalLineTo(9f); moveTo(18f, 17f); verticalLineTo(5f); moveTo(6f, 9f); lineTo(18f, 5f) }
}
