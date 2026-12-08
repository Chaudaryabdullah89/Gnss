package com.surveyx.gnss.v3.ui
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.surveyx.gnss.v3.core.Appearance
// SurveyX Digital's look, shared with Excel to KML, Traverse & Level and Slope Calculator:
// dark teal-navy bars, slate desk, white panels, high-visibility yellow for the main action.
internal val Navy = Color(0xFF0B2A35)
internal val NavyDeep = Color(0xFF071E26)
internal val Gold = Color(0xFFFFD100)
internal val OnNavy = Color(0xFFB7CED7)
private val Dark = darkColorScheme(primary=Gold,onPrimary=Color(0xFF171802),primaryContainer=Color(0xFF3A3410),onPrimaryContainer=Color(0xFFFFE97A),
    secondary=Color(0xFF34D399),onSecondary=Color(0xFF052E1F),tertiary=Color(0xFF7CC4D6),
    background=NavyDeep,onBackground=Color(0xFFE2E8F0),surface=Navy,onSurface=Color(0xFFE2E8F0),
    surfaceVariant=Color(0xFF0F3441),onSurfaceVariant=Color(0xFF94A3B8),outline=Color(0xFF1F4552),outlineVariant=Color(0xFF1A3C48),
    error=Color(0xFFF87171),onError=Color(0xFF3A1C1B))
private val Light = lightColorScheme(primary=Color(0xFF1D4E5E),onPrimary=Color.White,primaryContainer=Color(0xFFE3EEF1),onPrimaryContainer=Color(0xFF0B2A35),
    secondary=Color(0xFF047857),onSecondary=Color.White,tertiary=Color(0xFFB45309),
    background=Color(0xFFF1F5F9),onBackground=Color(0xFF0F172A),surface=Color.White,onSurface=Color(0xFF0F172A),
    surfaceVariant=Color(0xFFF8FAFC),onSurfaceVariant=Color(0xFF64748B),outline=Color(0xFFCBD5E1),outlineVariant=Color(0xFFE2E8F0),
    error=Color(0xFFDC2626),onError=Color.White)
// sunlight: black on white, the strongest contrast for a bright site
private val Sun = lightColorScheme(primary=Color(0xFF000000),onPrimary=Color.White,primaryContainer=Gold,onPrimaryContainer=Color.Black,background=Color.White,onBackground=Color.Black,surface=Color.White,onSurface=Color.Black,surfaceVariant=Color(0xFFEDEDED),onSurfaceVariant=Color.Black,outline=Color.Black,secondary=Color(0xFF005C32))
// one type scale for the whole app: 12 · 13 · 14 · 16 · 20 · 24
private val Type = Typography(
    headlineLarge=TextStyle(fontSize=24.sp,fontWeight=FontWeight.Bold,lineHeight=30.sp,letterSpacing=(-0.2).sp),
    headlineMedium=TextStyle(fontSize=20.sp,fontWeight=FontWeight.Bold,lineHeight=26.sp),
    titleLarge=TextStyle(fontSize=20.sp,fontWeight=FontWeight.SemiBold,lineHeight=26.sp),
    titleMedium=TextStyle(fontSize=16.sp,fontWeight=FontWeight.SemiBold,lineHeight=22.sp),
    titleSmall=TextStyle(fontSize=14.sp,fontWeight=FontWeight.SemiBold,lineHeight=20.sp),
    bodyLarge=TextStyle(fontSize=16.sp,lineHeight=24.sp),
    bodyMedium=TextStyle(fontSize=14.sp,lineHeight=20.sp),
    bodySmall=TextStyle(fontSize=13.sp,lineHeight=18.sp),
    labelLarge=TextStyle(fontSize=14.sp,fontWeight=FontWeight.SemiBold,lineHeight=20.sp),
    labelMedium=TextStyle(fontSize=12.sp,fontWeight=FontWeight.Medium,lineHeight=16.sp),
    labelSmall=TextStyle(fontSize=12.sp,fontWeight=FontWeight.Medium,lineHeight=16.sp))
private val Corners = Shapes(extraSmall=RoundedCornerShape(4.dp),small=RoundedCornerShape(6.dp),medium=RoundedCornerShape(8.dp),large=RoundedCornerShape(12.dp),extraLarge=RoundedCornerShape(16.dp))
@Composable fun SurveyTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val colors = when(appearance) { Appearance.DARK -> Dark; Appearance.LIGHT -> Light; Appearance.SUNLIGHT -> Sun; Appearance.SYSTEM -> if(isSystemInDarkTheme()) Dark else Light }
    MaterialTheme(colorScheme=colors,typography=Type,shapes=Corners,content=content)
}
