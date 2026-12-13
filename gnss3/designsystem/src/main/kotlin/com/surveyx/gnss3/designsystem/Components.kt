package com.surveyx.gnss3.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.surveyx.gnss3.model.FixQuality
import com.surveyx.gnss3.model.PositionStatus

/** A plain card: white on the warm page, a hairline edge, no shadow */
@Composable
fun SxCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: androidx.compose.ui.unit.Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.large
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, border = border, color = MaterialTheme.colorScheme.surface) { Column(Modifier.padding(padding), content = content) }
    else Surface(modifier = modifier.fillMaxWidth(), shape = shape, border = border, color = MaterialTheme.colorScheme.surface) { Column(Modifier.padding(padding), content = content) }
}

/** What the position is, in a pill: tap it for what that means */
@Composable
fun StatusChip(status: PositionStatus, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalStatusColors.current
    val (bg, fg) = when (status.quality.grade) { FixQuality.Grade.GOOD -> c.good to c.onGood; FixQuality.Grade.FAIR -> c.fair to c.onFair; FixQuality.Grade.BAD -> c.bad to c.onBad }
    Surface(onClick = onClick, shape = CircleShape, color = bg, modifier = modifier.heightIn(min = 40.dp).semantics { contentDescription = "Position: ${status.chipText()}. Tap for what this means." }) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(fg))
            Spacer(Modifier.width(8.dp))
            Text(status.chipText(), style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}

/** A sheet from the bottom with a short explanation and, if useful, one action */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplainSheet(title: String, body: String, onDismiss: () -> Unit, action: String? = null, onAction: () -> Unit = {}) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.size(10.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null) { Spacer(Modifier.size(18.dp)); PrimaryButton(action, onAction, Modifier.fillMaxWidth()) }
        }
    }
}

/** A task to start from Home: a big tap target with what it does */
@Composable
fun TaskCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 76.dp), shape = MaterialTheme.shapes.large, color = if (emphasis) cs.primary else cs.surface,
        border = if (emphasis) null else BorderStroke(1.dp, cs.outlineVariant)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).background(if (emphasis) cs.onPrimary.copy(alpha = .14f) else cs.surfaceContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (emphasis) (if (cs.primary.luminance() > .5f) cs.onPrimary else cs.tertiary) else cs.primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (emphasis) cs.onPrimary else cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = if (emphasis) cs.onPrimary.copy(alpha = .8f) else cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(SxIcons.Chevron, null, tint = if (emphasis) cs.onPrimary.copy(alpha = .7f) else cs.onSurfaceVariant)
        }
    }
}

/** The one main thing a screen does, in the thumb's reach; when it can't be done yet, it says why */
@Composable
fun MainActionBar(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, hint: String? = null, secondary: (@Composable () -> Unit)? = null) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (secondary != null) { secondary(); Spacer(Modifier.width(10.dp)) }
                Button(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = LocalSizes.current.mainAction), shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary)) {
                    Text(text, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    Button(onClick, modifier.heightIn(min = LocalSizes.current.touch), enabled = enabled, shape = MaterialTheme.shapes.medium) { Text(text, style = MaterialTheme.typography.labelLarge) }

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    OutlinedButton(onClick, modifier.heightIn(min = LocalSizes.current.touch), enabled = enabled, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) { Text(text, style = MaterialTheme.typography.labelLarge) }

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = TextButton(onClick, modifier.heightIn(min = 48.dp)) { Text(text, style = MaterialTheme.typography.labelLarge) }

/** Modes of a screen (Points · Long section · …): one row of pills, the chosen one filled */
@Composable
fun ModeChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Surface(onClick = { onSelect(i) }, shape = CircleShape, color = if (on) cs.primary else cs.surface, border = if (on) null else BorderStroke(1.dp, cs.outline),
                modifier = Modifier.heightIn(min = 44.dp).semantics { contentDescription = "$o mode" + if (on) ", selected" else "" }) {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), contentAlignment = Alignment.Center) { Text(o, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurface) }
            }
        }
    }
}

/** A row in a list: icon, what it is, a line about it, and a chevron */
@Composable
fun ListRow(title: String, subtitle: String?, onClick: () -> Unit, icon: ImageVector? = null, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = LocalSizes.current.touch + 8.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Box(Modifier.size(40.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }; Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 6.dp))
        Icon(SxIcons.Chevron, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A label and a number that lines up (coordinates, levels) */
@Composable
fun ValueTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = NumberStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Nothing here yet: what it will show, and the first thing to do */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.size(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.size(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) { Spacer(Modifier.size(16.dp)); SecondaryButton(action, onAction) }
    }
}

/** A screen's title, a line under it, and something on the right (a status chip, a button) */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

@Composable fun SectionTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp))

/** Bottom inset for content that sits above the main action bar */
fun Modifier.aboveSystemBars(): Modifier = this.navigationBarsPadding()
