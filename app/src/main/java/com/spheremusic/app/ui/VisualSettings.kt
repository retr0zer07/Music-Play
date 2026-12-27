package com.spheremusic.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

enum class AccentStyle(
    val label: String,
    val primary: Color,
    val secondary: Color,
    val background: Color,
) {
    SPHERE("Sphere", Color(0xFFC5B3FF), Color(0xFFD6F5BC), Color(0xFF171123)),
    NEON("Neon", Color(0xFFFF4FD8), Color(0xFF6DFFB3), Color(0xFF1A0717)),
    AURORA("Aurora", Color(0xFF58E6D9), Color(0xFFB5FF6D), Color(0xFF071A1B)),
    LAVA("Lava", Color(0xFFFF6B45), Color(0xFFFFD15C), Color(0xFF200C08)),
    ARCTIC("Arctic", Color(0xFF8CD7FF), Color(0xFFE1F5FF), Color(0xFF07131D)),
    ORCHID("Orchid", Color(0xFFDA8CFF), Color(0xFFFF9BCB), Color(0xFF1A0D20)),
    CITRUS("Citrus", Color(0xFFC8FF4D), Color(0xFF58FFD1), Color(0xFF111A08)),
    MONO("Mono", Color(0xFFF1F1F1), Color(0xFFA8A8A8), Color(0xFF111111)),
    LIME("Lime", Color(0xFFC7FF42), Color(0xFF95D91D), Color(0xFF081007)),
}

enum class CoverStyle {
    VINYL,
    SQUARE,
    FLOATING,
}

enum class SurfaceStyle(val label: String) {
    SOFT("Sphere Soft"),
    EDGE("Sphere Edge"),
}

enum class DensityStyle { COMFORTABLE, COMPACT }

data class VisualSettings(
    val surfaceStyle: SurfaceStyle = SurfaceStyle.SOFT,
    val accent: AccentStyle = AccentStyle.LIME,
    val coverStyle: CoverStyle = CoverStyle.SQUARE,
    val density: DensityStyle = DensityStyle.COMFORTABLE,
    val motion: Boolean = true,
    val atmosphere: Float = 0.72f,
    val lrclibLyrics: Boolean = false,
    val onlineMetadata: Boolean = false,
    val crossfadeSeconds: Float = 0f,
    val gaplessPlayback: Boolean = true,
    val playWithOtherApps: Boolean = false,
)

class VisualSettingsState internal constructor(
    private val context: Context,
    initial: VisualSettings,
) {
    var value by mutableStateOf(initial)
        private set

    fun update(settings: VisualSettings) {
        value = settings
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACCENT, settings.accent.name)
            .putString(KEY_SURFACE_STYLE, settings.surfaceStyle.name)
            .putString(KEY_COVER_STYLE, settings.coverStyle.name)
            .putString(KEY_DENSITY, settings.density.name)
            .putBoolean(KEY_MOTION, settings.motion)
            .putFloat(KEY_ATMOSPHERE, settings.atmosphere)
            .putBoolean(KEY_LRCLIB_LYRICS, settings.lrclibLyrics)
            .putBoolean(KEY_ONLINE_METADATA, settings.onlineMetadata)
            .putFloat(KEY_CROSSFADE_SECONDS, settings.crossfadeSeconds)
            .putBoolean(KEY_GAPLESS_PLAYBACK, settings.gaplessPlayback)
            .putBoolean(KEY_PLAY_WITH_OTHER_APPS, settings.playWithOtherApps)
            .apply()
    }
}

@Composable
fun rememberVisualSettings(): VisualSettingsState {
    val context = LocalContext.current
    return remember(context) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val accent = preferences.getString(KEY_ACCENT, AccentStyle.LIME.name)
            ?.let { runCatching { AccentStyle.valueOf(it) }.getOrNull() }
            ?: AccentStyle.LIME
        val coverStyle = preferences.getString(KEY_COVER_STYLE, CoverStyle.SQUARE.name)
            ?.let { runCatching { CoverStyle.valueOf(it) }.getOrNull() }
            ?: CoverStyle.SQUARE
        val density = preferences.getString(KEY_DENSITY, DensityStyle.COMFORTABLE.name)
            ?.let { runCatching { DensityStyle.valueOf(it) }.getOrNull() }
            ?: DensityStyle.COMFORTABLE
        val surfaceStyle = preferences.getString(KEY_SURFACE_STYLE, SurfaceStyle.SOFT.name)
            ?.let { runCatching { SurfaceStyle.valueOf(it) }.getOrNull() }
            ?: SurfaceStyle.SOFT
        VisualSettingsState(
            context,
            VisualSettings(
                accent = accent,
                surfaceStyle = surfaceStyle,
                coverStyle = coverStyle,
                density = density,
                motion = preferences.getBoolean(KEY_MOTION, true),
                atmosphere = preferences.getFloat(KEY_ATMOSPHERE, 0.72f).coerceIn(0f, 1f),
                lrclibLyrics = preferences.getBoolean(KEY_LRCLIB_LYRICS, false),
                onlineMetadata = preferences.getBoolean(KEY_ONLINE_METADATA, false),
                crossfadeSeconds = preferences.getFloat(KEY_CROSSFADE_SECONDS, 0f).coerceIn(0f, 12f),
                gaplessPlayback = preferences.getBoolean(KEY_GAPLESS_PLAYBACK, true),
                playWithOtherApps = preferences.getBoolean(KEY_PLAY_WITH_OTHER_APPS, false),
            ),
        )
    }
}

internal const val PLAYBACK_PREFERENCES_NAME = "sphere_appearance"
private const val PREFERENCES_NAME = PLAYBACK_PREFERENCES_NAME
private const val KEY_ACCENT = "accent"
private const val KEY_COVER_STYLE = "cover_style"
private const val KEY_DENSITY = "density"
private const val KEY_SURFACE_STYLE = "surface_style"
private const val KEY_MOTION = "motion"
private const val KEY_ATMOSPHERE = "atmosphere"
private const val KEY_LRCLIB_LYRICS = "lrclib_lyrics"
private const val KEY_ONLINE_METADATA = "online_metadata"
internal const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
internal const val KEY_GAPLESS_PLAYBACK = "gapless_playback"
internal const val KEY_PLAY_WITH_OTHER_APPS = "play_with_other_apps"

fun VisualSettings.surfaceShape(radius: Int, alternateCut: Boolean = false): Shape = when (surfaceStyle) {
    SurfaceStyle.SOFT -> RoundedCornerShape(radius.dp)
    SurfaceStyle.EDGE -> if (alternateCut) androidx.compose.foundation.shape.CutCornerShape((radius / 2).dp) else RectangleShape
}
