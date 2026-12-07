package com.tamillive.tv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tamillive.tv.data.repo.ThemeMode

object Brand {
    val Violet = Color(0xFF6D4AFF)
    val VioletLight = Color(0xFF8B6CFF)
    val Pink = Color(0xFFFF4D7D)
    val Live = Color(0xFFFF3B5C)
    val Gold = Color(0xFFFFC857)
    val gradient = Brush.linearGradient(listOf(Violet, Pink))
    val gradientSoft = Brush.linearGradient(listOf(Color(0xFF8B6CFF), Color(0xFFFF6B9A)))
    val heroDark = Brush.verticalGradient(listOf(Color(0xFF241A4F), Color(0xFF0B0D16)))
}

private val DarkColors = darkColorScheme(
    primary = Brand.VioletLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B2260),
    onPrimaryContainer = Color(0xFFE5DEFF),
    secondary = Brand.Pink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5A1A33),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Brand.Gold,
    background = Color(0xFF0B0D16),
    onBackground = Color(0xFFEDEFFA),
    surface = Color(0xFF12152A),
    onSurface = Color(0xFFEDEFFA),
    surfaceVariant = Color(0xFF1B1F3A),
    onSurfaceVariant = Color(0xFFA9AFCB),
    surfaceContainer = Color(0xFF161A31),
    surfaceContainerHigh = Color(0xFF1B1F3A),
    surfaceContainerHighest = Color(0xFF222748),
    outline = Color(0xFF3A4070),
    outlineVariant = Color(0xFF262B4D),
    error = Color(0xFFFF6B7D)
)

private val LightColors = lightColorScheme(
    primary = Brand.Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E1FF),
    onPrimaryContainer = Color(0xFF22005D),
    secondary = Color(0xFFE8336D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF3E001A),
    tertiary = Color(0xFFB07A00),
    background = Color(0xFFF3F4FA),
    onBackground = Color(0xFF14172B),
    surface = Color.White,
    onSurface = Color(0xFF14172B),
    surfaceVariant = Color(0xFFE9EBF6),
    onSurfaceVariant = Color(0xFF5B617F),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F1FA),
    surfaceContainerHighest = Color(0xFFE9EBF6),
    outline = Color(0xFFB6BBD6),
    outlineVariant = Color(0xFFDCDFF0),
    error = Color(0xFFD62B45)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

@Composable
fun TamilTvTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
