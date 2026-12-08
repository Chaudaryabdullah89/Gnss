package com.surveyx.gnss.v3.ui
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.surveyx.gnss.v3.core.Appearance
private val Navy = Color(0xFF081525)
private val Gold = Color(0xFFE9B949)
private val Dark = darkColorScheme(primary=Gold,onPrimary=Navy,primaryContainer=Color(0xFF493713),onPrimaryContainer=Color(0xFFFFE4A3),background=Navy,onBackground=Color(0xFFF5F7FA),surface=Color(0xFF14263C),onSurface=Color(0xFFF5F7FA),surfaceVariant=Color(0xFF20364C),onSurfaceVariant=Color(0xFFB9C9D9),outline=Color(0xFF567087),secondary=Color(0xFF27D99A))
private val Light = lightColorScheme(primary=Color(0xFF775700),onPrimary=Color.White,primaryContainer=Color(0xFFFFE5A1),onPrimaryContainer=Navy,background=Color(0xFFF1F5F9),onBackground=Navy,surface=Color.White,onSurface=Navy,surfaceVariant=Color(0xFFE1E9F2),onSurfaceVariant=Color(0xFF40556B),outline=Color(0xFF667D91),secondary=Color(0xFF126A4B))
private val Sun = lightColorScheme(primary=Color(0xFF000000),onPrimary=Color.White,primaryContainer=Color(0xFFFFD54F),onPrimaryContainer=Color.Black,background=Color.White,onBackground=Color.Black,surface=Color.White,onSurface=Color.Black,surfaceVariant=Color(0xFFE5E5E5),onSurfaceVariant=Color.Black,outline=Color.Black,secondary=Color(0xFF005C32))
private val Type = Typography(headlineLarge=TextStyle(fontSize=30.sp,fontWeight=FontWeight.Bold,lineHeight=36.sp),titleLarge=TextStyle(fontSize=22.sp,fontWeight=FontWeight.SemiBold,lineHeight=28.sp),titleMedium=TextStyle(fontSize=16.sp,fontWeight=FontWeight.SemiBold,lineHeight=22.sp),bodyMedium=TextStyle(fontSize=14.sp,lineHeight=20.sp),labelMedium=TextStyle(fontSize=12.sp,fontWeight=FontWeight.Medium,lineHeight=16.sp))
@Composable fun SurveyTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val colors = when(appearance) { Appearance.DARK -> Dark; Appearance.LIGHT -> Light; Appearance.SUNLIGHT -> Sun; Appearance.SYSTEM -> if(isSystemInDarkTheme()) Dark else Light }
    MaterialTheme(colorScheme=colors,typography=Type,content=content)
}
