package com.spheremusic.app.ui

import android.content.Intent
import android.net.Uri
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spheremusic.app.R
import com.spheremusic.app.data.Song

@Composable
fun SettingsScreen(
    settings: VisualSettings,
    previewSong: Song? = null,
    songCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onChange: (VisualSettings) -> Unit,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onRefresh: () -> Unit,
    onLyricsFolder: () -> Unit,
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(context, R.string.about_link_error, Toast.LENGTH_SHORT).show()
        }
    }
    fun shareApp() {
        try {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.about_share_text, REPOSITORY_URL))
                    },
                    context.getString(R.string.about_share),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(context, R.string.about_link_error, Toast.LENGTH_SHORT).show()
        }
    }
    var selectedSection by rememberSaveable { mutableStateOf(SettingsSection.APPEARANCE) }
    val sectionListState = rememberLazyListState()
    LaunchedEffect(selectedSection) { sectionListState.scrollToItem(0) }
    Column(Modifier.fillMaxSize().background(settings.accent.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) {
                Icon(Icons.Rounded.ArrowBack, stringResource(R.string.back))
            }
            Icon(Icons.Rounded.Settings, null, Modifier.padding(start = 8.dp), tint = settings.accent.primary)
            Text(
                stringResource(R.string.settings_title),
                Modifier.weight(1f).padding(start = 11.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 16.dp),
        ) {
            items(SettingsSection.entries) { section ->
                SettingsSectionChip(
                    title = section.title,
                    selected = section == selectedSection,
                    onClick = { selectedSection = section },
                )
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = sectionListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (selectedSection == SettingsSection.APPEARANCE) {
            item {
                Text(
                    stringResource(R.string.settings_section_appearance),
                    color = settings.accent.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                AppearanceSection {
                    Text(stringResource(R.string.surface_style), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SurfaceStyle.entries.forEach { style ->
                            SurfaceStyleCard(
                                style = style,
                                selected = settings.surfaceStyle == style,
                                modifier = Modifier.weight(1f),
                            ) { onChange(settings.copy(surfaceStyle = style)) }
                        }
                    }
                }
            }
            item {
                AppearanceSection {
                    Text(stringResource(R.string.appearance_color), style = MaterialTheme.typography.labelLarge)
                    LazyRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(AccentStyle.entries) { accent ->
                            AccentButton(accent, settings.accent == accent) {
                                onChange(settings.copy(accent = accent))
                            }
                        }
                    }
                }
            }
            item {
                AppearanceSection {
                    Text(stringResource(R.string.appearance_player), style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CoverStyle.entries) { style ->
                            CoverStyleCard(
                                song = previewSong,
                                style = style,
                                selected = settings.coverStyle == style,
                            ) { onChange(settings.copy(coverStyle = style)) }
                        }
                    }
                }
            }
            item {
                AppearanceSection {
                    Text(stringResource(R.string.density), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DensityStyle.entries.forEach { density ->
                            DensityCard(
                                density = density,
                                selected = settings.density == density,
                                modifier = Modifier.weight(1f),
                            ) { onChange(settings.copy(density = density)) }
                        }
                    }
                }
            }
            item {
                AppearanceSection {
                    Text(stringResource(R.string.appearance_atmosphere), style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.atmosphere,
                        onValueChange = { onChange(settings.copy(atmosphere = it)) },
                        valueRange = 0.15f..1f,
                    )
                }
            }
            item {
                PreferenceSwitch(
                    title = R.string.appearance_motion,
                    help = R.string.appearance_motion_help,
                    checked = settings.motion,
                ) { onChange(settings.copy(motion = it)) }
            }
            }
            if (selectedSection == SettingsSection.PLAYBACK) {
            item {
                SettingsSectionTitle(R.string.settings_section_playback, settings)
            }
            item {
                AppearanceSection {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = settings.accent.primary)
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text(stringResource(R.string.crossfade_title), style = MaterialTheme.typography.labelLarge)
                            Text(stringResource(R.string.crossfade_help), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            if (settings.crossfadeSeconds <= 0f) stringResource(R.string.off)
                            else stringResource(R.string.crossfade_seconds, settings.crossfadeSeconds.toInt()),
                            color = settings.accent.primary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Slider(
                        value = settings.crossfadeSeconds,
                        onValueChange = { onChange(settings.copy(crossfadeSeconds = it)) },
                        valueRange = 0f..12f,
                        steps = 11,
                    )
                }
            }
            item {
                PreferenceSwitch(
                    title = R.string.gapless_title,
                    help = R.string.gapless_help,
                    checked = settings.gaplessPlayback,
                ) { onChange(settings.copy(gaplessPlayback = it)) }
            }
            item {
                PreferenceSwitch(
                    title = R.string.play_with_other_apps_title,
                    help = R.string.play_with_other_apps_help,
                    checked = settings.playWithOtherApps,
                ) { onChange(settings.copy(playWithOtherApps = it)) }
            }
            item {
                Text(
                    stringResource(R.string.settings_online_content),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                PreferenceSwitch(
                    title = R.string.online_metadata,
                    help = R.string.online_metadata_help,
                    checked = settings.onlineMetadata,
                ) { onChange(settings.copy(onlineMetadata = it)) }
            }
            item {
                PreferenceSwitch(
                    title = R.string.lrclib_lyrics,
                    help = R.string.lrclib_lyrics_help,
                    checked = settings.lrclibLyrics,
                ) { onChange(settings.copy(lrclibLyrics = it)) }
            }
            }
            if (selectedSection == SettingsSection.LIBRARY) {
            item {
                Text(
                    stringResource(R.string.settings_section_library),
                    color = settings.accent.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Refresh,
                    R.string.settings_refresh_library,
                    R.string.settings_refresh_library_help,
                    onRefresh,
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.FolderOpen,
                    R.string.lyrics_folder,
                    R.string.lyrics_auto_help,
                    onLyricsFolder,
                )
            }
            item { ExtensionSettingsSection(settings) }
            }
            if (selectedSection == SettingsSection.ACCOUNT) {
            item {
                Text(
                    stringResource(R.string.settings_section_account),
                    color = settings.accent.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Person,
                    R.string.settings_edit_profile,
                    R.string.settings_profile_summary,
                    onProfile,
                    trailing = "$songCount · $favoriteCount · $playlistCount",
                )
            }
            }
            if (selectedSection == SettingsSection.ABOUT) {
            item { SettingsSectionTitle(R.string.settings_section_about, settings) }
            item {
                SettingsActionRow(
                    Icons.Rounded.Info, R.string.about_version, R.string.about_version_help,
                    onClick = { openUrl(RELEASES_URL) },
                    trailing = com.spheremusic.app.BuildConfig.VERSION_NAME,
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Favorite, R.string.about_github, R.string.about_github_help,
                    onClick = { openUrl(PROFILE_URL) },
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Share, R.string.about_share, R.string.about_share_help,
                    onClick = ::shareApp,
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Description, R.string.about_privacy, R.string.about_legal_help,
                    onClick = { openUrl(PRIVACY_URL) },
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.OpenInNew, R.string.about_terms, R.string.about_legal_help,
                    onClick = { openUrl(TERMS_URL) },
                )
            }
            item {
                SettingsActionRow(
                    Icons.Rounded.Code, R.string.about_license, R.string.about_license_help,
                    onClick = { openUrl(LICENSE_URL) },
                )
            }
            }
        }
    }
}

private enum class SettingsSection(val title: Int) {
    APPEARANCE(R.string.settings_section_appearance),
    PLAYBACK(R.string.settings_section_playback),
    LIBRARY(R.string.settings_section_library),
    ACCOUNT(R.string.settings_section_account),
    ABOUT(R.string.settings_section_about),
}

@Composable
private fun SettingsSectionChip(title: Int, selected: Boolean, onClick: () -> Unit) {
    val shape = LocalVisualSettings.current.surfaceShape(14)
    Row(
        Modifier.clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else SphereElevated.copy(alpha = 0.65f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(title),
            color = if (selected) MaterialTheme.colorScheme.background else SphereMuted,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: Int, settings: VisualSettings) {
    Text(
        stringResource(title),
        color = settings.accent.primary,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: Int,
    help: Int,
    onClick: () -> Unit,
    trailing: String? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(LocalVisualSettings.current.surfaceShape(18))
            .background(SphereElevated.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(stringResource(title), fontWeight = FontWeight.SemiBold)
            Text(stringResource(help), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
        }
        trailing?.let {
            Text(it, color = SphereMuted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DensityCard(
    density: DensityStyle,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = LocalVisualSettings.current.surfaceShape(16)
    Column(
        modifier.height(64.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else SphereSurface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(
                if (density == DensityStyle.COMFORTABLE) R.string.density_comfortable else R.string.density_compact,
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun AppearanceSection(content: @Composable () -> Unit) {
    val shape = LocalVisualSettings.current.surfaceShape(18)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(SphereElevated.copy(alpha = 0.65f)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = { content() },
    )
}

@Composable
private fun AccentButton(accent: AccentStyle, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(62.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(if (selected) 48.dp else 44.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent.primary, accent.secondary, accent.background)))
                .border(
                    width = if (selected) 4.dp else 1.dp,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                    shape = CircleShape,
                ),
        )
        Text(
            accent.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else SphereMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun PreferenceSwitch(
    title: Int,
    help: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val shape = LocalVisualSettings.current.surfaceShape(18)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(SphereElevated.copy(alpha = 0.65f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(help), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SurfaceStyleCard(
    style: SurfaceStyle,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = if (style == SurfaceStyle.SOFT) RoundedCornerShape(18.dp) else RectangleShape
    Column(
        modifier.height(94.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else SphereSurface)
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) {
                Box(
                    Modifier.weight(1f).height(26.dp).clip(shape)
                        .background(if (it == 1) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                )
            }
        }
        Text(
            style.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun CoverStyleCard(
    song: Song?,
    style: CoverStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier.width(104.dp).clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else SphereSurface)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            when (style) {
                CoverStyle.VINYL -> {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(Color(0xFF09090C)))
                    Artwork(song, Modifier.fillMaxWidth(0.62f).aspectRatio(1f).clip(CircleShape))
                }
                CoverStyle.SQUARE -> Artwork(song, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(10.dp))
                CoverStyle.FLOATING -> {
                    Artwork(
                        song,
                        Modifier.fillMaxWidth(0.78f).aspectRatio(1f)
                            .graphicsLayer { rotationZ = -7f; translationX = -5.dp.toPx() }
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                        RoundedCornerShape(10.dp),
                    )
                    Artwork(
                        song,
                        Modifier.fillMaxWidth(0.78f).aspectRatio(1f)
                            .graphicsLayer {
                                rotationZ = 5f
                                translationX = 7.dp.toPx()
                                shadowElevation = 10.dp.toPx()
                            },
                        RoundedCornerShape(10.dp),
                    )
                }
            }

        }
        Text(
            stringResource(
                when (style) {
                    CoverStyle.VINYL -> R.string.appearance_vinyl
                    CoverStyle.SQUARE -> R.string.appearance_square
                    CoverStyle.FLOATING -> R.string.appearance_floating
                },
            ),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else SphereMuted,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

private const val REPOSITORY_URL = "https://github.com/retr0zer07/Music-Play"
private const val PROFILE_URL = "https://github.com/retr0zer07"
private const val RELEASES_URL = "$REPOSITORY_URL/releases/latest"
private const val PRIVACY_URL = "$REPOSITORY_URL/blob/main/PRIVACY.md"
private const val TERMS_URL = "$REPOSITORY_URL/blob/main/TERMS.md"
private const val LICENSE_URL = "$REPOSITORY_URL/blob/main/LICENSE"
