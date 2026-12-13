package com.surveyx.gnss3.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Calm and simple: a warm off-white page, one deep teal for actions, gold for the one main action. */
private val Light = lightColorScheme(
    primary = Color(0xFF13404D), onPrimary = Color.White, primaryContainer = Color(0xFFD9E9EC), onPrimaryContainer = Color(0xFF0B2A33),
    secondary = Color(0xFF6E6A62), onSecondary = Color.White, secondaryContainer = Color(0xFFDCEAEC), onSecondaryContainer = Color(0xFF0B2A33),
    tertiaryContainer = Color(0xFFFBEBC2), onTertiaryContainer = Color(0xFF3A2C00), surfaceContainerLowest = Color.White, surfaceContainerHighest = Color(0xFFE4DFD5),
    tertiary = Color(0xFFF2C14E), onTertiary = Color(0xFF2A2000),
    background = Color(0xFFF7F5F0), onBackground = Color(0xFF1F1D1A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1F1D1A),
    surfaceVariant = Color(0xFFEFEBE3), onSurfaceVariant = Color(0xFF6E6A62),
    surfaceContainerLow = Color(0xFFFBFAF7), surfaceContainer = Color(0xFFF2EFE8), surfaceContainerHigh = Color(0xFFEBE7DE),
    outline = Color(0xFFD9D3C7), outlineVariant = Color(0xFFE6E1D7),
    error = Color(0xFFB42318), onError = Color.White, errorContainer = Color(0xFFFDE7E4), onErrorContainer = Color(0xFF7A1A12),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8FC6D3), onPrimary = Color(0xFF06262E), primaryContainer = Color(0xFF1E4A55), onPrimaryContainer = Color(0xFFD9EEF2),
    secondary = Color(0xFFA8A298), onSecondary = Color(0xFF1A1917), secondaryContainer = Color(0xFF1E4A55), onSecondaryContainer = Color(0xFFD9EEF2),
    tertiaryContainer = Color(0xFF4A3A10), onTertiaryContainer = Color(0xFFFBEBC2), surfaceContainerLowest = Color(0xFF141312), surfaceContainerHighest = Color(0xFF3A3632),
    tertiary = Color(0xFFF2C14E), onTertiary = Color(0xFF2A2000),
    background = Color(0xFF1A1917), onBackground = Color(0xFFECE8E1),
    surface = Color(0xFF242220), onSurface = Color(0xFFECE8E1),
    surfaceVariant = Color(0xFF2E2B28), onSurfaceVariant = Color(0xFFA8A298),
    surfaceContainerLow = Color(0xFF201E1C), surfaceContainer = Color(0xFF2A2825), surfaceContainerHigh = Color(0xFF33302C),
    outline = Color(0xFF45413B), outlineVariant = Color(0xFF3A3632),
    error = Color(0xFFF2877D), onError = Color(0xFF3B0905), errorContainer = Color(0xFF4A1612), onErrorContainer = Color(0xFFFDE7E4),
)

/** Colours for position quality: good, fair and bad, readable in sun and at night */
@Immutable data class StatusColors(val good: Color, val onGood: Color, val fair: Color, val onFair: Color, val bad: Color, val onBad: Color)
private val LightStatus = StatusColors(Color(0xFFDCF3E3), Color(0xFF0F5A2C), Color(0xFFFBEFD2), Color(0xFF7A4B00), Color(0xFFF7E1DE), Color(0xFF8A1C12))
private val DarkStatus = StatusColors(Color(0xFF173B25), Color(0xFF9BE3B4), Color(0xFF3D3015), Color(0xFFF2C978), Color(0xFF3E1C18), Color(0xFFF2A69D))

/** Sizes: everything a thumb touches is at least 56 dp (64 in glove mode) */
@Immutable data class Sizes(val touch: Dp, val mainAction: Dp, val gap: Dp)
private val NormalSizes = Sizes(touch = 56.dp, mainAction = 64.dp, gap = 16.dp)
private val GloveSizes = Sizes(touch = 64.dp, mainAction = 76.dp, gap = 18.dp)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }
val LocalSizes = staticCompositionLocalOf { NormalSizes }

private val Numbers = TextStyle(fontFeatureSettings = "tnum")
private val Type = Typography().let { t ->
    Typography(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
        bodyLarge = t.bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
        bodyMedium = t.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    )
}
/** Numbers that line up: coordinates, levels, distances */
val NumberStyle @Composable get() = MaterialTheme.typography.titleLarge.merge(Numbers)
val BigNumberStyle @Composable get() = MaterialTheme.typography.headlineMedium.merge(Numbers)

enum class Appearance { SYSTEM, LIGHT, DARK }

@Composable
fun SurveyXTheme(appearance: Appearance = Appearance.SYSTEM, gloveMode: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (appearance) { Appearance.SYSTEM -> isSystemInDarkTheme(); Appearance.LIGHT -> false; Appearance.DARK -> true }
    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatus else LightStatus, LocalSizes provides if (gloveMode) GloveSizes else NormalSizes) {
        MaterialTheme(
            colorScheme = if (dark) Dark else Light,
            typography = Type,
            shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp)),
            content = content,
        )
    }
}
