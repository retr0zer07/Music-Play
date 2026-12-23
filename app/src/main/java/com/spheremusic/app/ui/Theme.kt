package com.spheremusic.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val SphereBackground = Color(0xFF0E1014)
val SphereSurface = Color(0xFF1B1E25)
val SphereElevated = Color(0xFF252932)
val SpherePurple = Color(0xFFC5B3FF)
val SphereMint = Color(0xFFD6F5BC)
val SphereMuted = Color(0xFFADB2C0)

val LocalVisualSettings = staticCompositionLocalOf { VisualSettings() }

private val SphereTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-1).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.3).sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)

@Composable
fun SphereTheme(settings: VisualSettings = VisualSettings(), content: @Composable () -> Unit) {
    val accent = settings.accent.primary
    val secondary = settings.accent.secondary
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF22143C),
            secondary = secondary,
            background = settings.accent.background,
            surface = androidx.compose.ui.graphics.lerp(settings.accent.background, SphereSurface, 0.72f),
            surfaceVariant = androidx.compose.ui.graphics.lerp(settings.accent.background, SphereElevated, 0.65f),
            outline = SphereMuted.copy(alpha = 0.45f),
            outlineVariant = Color(0xFF353A45),
            onBackground = Color(0xFFF4F0FA),
            onSurface = Color(0xFFF4F0FA),
            onSurfaceVariant = SphereMuted,
        ),
        typography = SphereTypography,
        shapes = Shapes(
            small = if (settings.surfaceStyle == SurfaceStyle.SOFT) RoundedCornerShape(8.dp) else CutCornerShape(4.dp),
            medium = if (settings.surfaceStyle == SurfaceStyle.SOFT) RoundedCornerShape(16.dp) else CutCornerShape(8.dp),
            large = if (settings.surfaceStyle == SurfaceStyle.SOFT) RoundedCornerShape(24.dp) else CutCornerShape(12.dp),
        ),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalVisualSettings provides settings,
            content = content,
        )
    }
}
