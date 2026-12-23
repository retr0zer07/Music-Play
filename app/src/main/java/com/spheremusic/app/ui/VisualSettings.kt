package com.spheremusic.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class AccentStyle(val primary: Color, val secondary: Color) {
    SPHERE(Color(0xFFC5B3FF), Color(0xFFD6F5BC)),
    OCEAN(Color(0xFF8CCBFF), Color(0xFF80E8D0)),
    SUNSET(Color(0xFFFFB59A), Color(0xFFFFD18C)),
    ROSE(Color(0xFFFFA8C5), Color(0xFFC7B8FF)),
}

enum class CoverStyle {
    VINYL,
    SQUARE,
    FLOATING,
}

data class VisualSettings(
    val accent: AccentStyle = AccentStyle.SPHERE,
    val coverStyle: CoverStyle = CoverStyle.VINYL,
    val motion: Boolean = true,
    val atmosphere: Float = 0.72f,
    val lrclibLyrics: Boolean = false,
    val onlineMetadata: Boolean = false,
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
            .putString(KEY_COVER_STYLE, settings.coverStyle.name)
            .putBoolean(KEY_MOTION, settings.motion)
            .putFloat(KEY_ATMOSPHERE, settings.atmosphere)
            .putBoolean(KEY_LRCLIB_LYRICS, settings.lrclibLyrics)
            .putBoolean(KEY_ONLINE_METADATA, settings.onlineMetadata)
            .apply()
    }
}

@Composable
fun rememberVisualSettings(): VisualSettingsState {
    val context = LocalContext.current
    return remember(context) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val accent = preferences.getString(KEY_ACCENT, AccentStyle.SPHERE.name)
            ?.let { runCatching { AccentStyle.valueOf(it) }.getOrNull() }
            ?: AccentStyle.SPHERE
        val coverStyle = preferences.getString(KEY_COVER_STYLE, CoverStyle.VINYL.name)
            ?.let { runCatching { CoverStyle.valueOf(it) }.getOrNull() }
            ?: CoverStyle.VINYL
        VisualSettingsState(
            context,
            VisualSettings(
                accent = accent,
                coverStyle = coverStyle,
                motion = preferences.getBoolean(KEY_MOTION, true),
                atmosphere = preferences.getFloat(KEY_ATMOSPHERE, 0.72f).coerceIn(0f, 1f),
                lrclibLyrics = preferences.getBoolean(KEY_LRCLIB_LYRICS, false),
                onlineMetadata = preferences.getBoolean(KEY_ONLINE_METADATA, false),
            ),
        )
    }
}

private const val PREFERENCES_NAME = "sphere_appearance"
private const val KEY_ACCENT = "accent"
private const val KEY_COVER_STYLE = "cover_style"
private const val KEY_MOTION = "motion"
private const val KEY_ATMOSPHERE = "atmosphere"
private const val KEY_LRCLIB_LYRICS = "lrclib_lyrics"
private const val KEY_ONLINE_METADATA = "online_metadata"
