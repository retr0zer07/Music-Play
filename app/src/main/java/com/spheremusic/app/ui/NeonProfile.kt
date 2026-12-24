package com.spheremusic.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.spheremusic.app.BuildConfig
import com.spheremusic.app.R
import com.spheremusic.app.data.AppRelease
import com.spheremusic.app.data.AppUpdater
import com.spheremusic.app.data.ProfileSnapshot
import com.spheremusic.app.data.ProfileStore
import com.spheremusic.app.data.UpdateDownloadResult
import java.io.File
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
internal fun NeonProfile(
    settings: VisualSettings,
    songCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onChange: (VisualSettings) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updater = remember(context) { AppUpdater(context.applicationContext) }
    val profileStore = remember(context) { ProfileStore(context) }
    var profile by remember { mutableStateOf(profileStore.snapshot()) }
    var editName by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(profile.name) }
    var photoError by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppRelease?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var updatePermissionIntent by remember { mutableStateOf<Intent?>(null) }
    var updateMessage by remember { mutableStateOf<Int?>(null) }
    val unknownSources = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        downloadedApk?.let { apk ->
            updatePermissionIntent = null
            when (val result = updater.install(apk)) {
                is UpdateDownloadResult.Ready -> availableUpdate = null
                is UpdateDownloadResult.PermissionRequired -> updatePermissionIntent = result.settingsIntent
            }
        }
    }
    val selectPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            profileStore.savePhoto(uri)
            profile = profileStore.snapshot()
            photoError = false
        } catch (error: IOException) {
            photoError = true
        } catch (error: SecurityException) {
            photoError = true
        }
    }
    LaunchedEffect(profileStore) {
        while (isActive) {
            profile = profileStore.snapshot()
            delay(1_500)
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item("profile") {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(settings.accent.background, Color.White.copy(alpha = 0.055f))))
                    .padding(23.dp),
            ) {
                Box(
                    Modifier.size(82.dp).clip(RoundedCornerShape(27.dp))
                        .background(Brush.linearGradient(listOf(settings.accent.primary, settings.accent.secondary))),
                    contentAlignment = Alignment.Center,
                ) {
                    profile.photoUri?.let { photo ->
                        Image(
                            rememberAsyncImagePainter(Uri.parse(photo)),
                            contentDescription = stringResource(R.string.profile_photo),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } ?: Text(
                        profile.name.firstOrNull()?.uppercase() ?: "S",
                        color = settings.accent.background,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    IconButton(
                        onClick = {
                            selectPhoto.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.align(Alignment.BottomEnd).size(30.dp)
                            .background(settings.accent.primary, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Edit, stringResource(R.string.profile_edit_photo), tint = settings.accent.background)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.profile_space), color = settings.accent.primary, style = MaterialTheme.typography.labelLarge)
                        Text(profile.name, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = {
                        name = profile.name
                        editName = true
                    }) {
                        Icon(Icons.Rounded.Edit, stringResource(R.string.profile_edit_name), tint = settings.accent.primary)
                    }
                }
                Text(stringResource(R.string.profile_body), Modifier.padding(top = 6.dp), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                if (photoError) {
                    Text(
                        stringResource(R.string.profile_photo_error),
                        Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
        item("wrapped") {
            WrappedCard(profile, settings)
        }
        item("updates") {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.045f)).padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = settings.accent.primary)
                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                        Text(stringResource(R.string.app_update_title), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                            color = SphereMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (checkingUpdate) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                    } else {
                        Button(onClick = {
                            checkingUpdate = true
                            updateMessage = null
                            scope.launch {
                                try {
                                    availableUpdate = updater.latestRelease(BuildConfig.VERSION_NAME)
                                    updateMessage = if (availableUpdate == null) R.string.app_update_current else null
                                } catch (error: Exception) {
                                    android.util.Log.e("SphereMusic", "Update check failed", error)
                                    updateMessage = R.string.app_update_error
                                } finally {
                                    checkingUpdate = false
                                }
                            }
                        }) {
                            Text(stringResource(R.string.app_update_check))
                        }
                    }
                }
                updateMessage?.let {
                    Text(
                        stringResource(it),
                        Modifier.padding(top = 10.dp),
                        color = if (it == R.string.app_update_error) MaterialTheme.colorScheme.error else SphereMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item("stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NeonStat(Modifier.weight(1f), songCount, stringResource(R.string.songs))
                NeonStat(Modifier.weight(1f), favoriteCount, stringResource(R.string.favorites))
                NeonStat(Modifier.weight(1f), playlistCount, stringResource(R.string.playlists))
            }
        }
        item("palette") {
            ProfileTitle(R.string.appearance_color)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AccentStyle.entries) { accent ->
                    Box(
                        Modifier.size(if (settings.accent == accent) 52.dp else 46.dp).clip(RoundedCornerShape(17.dp))
                            .background(Brush.linearGradient(listOf(accent.primary, accent.secondary, accent.background)))
                            .border(if (settings.accent == accent) 3.dp else 1.dp, Color.White.copy(alpha = if (settings.accent == accent) 1f else 0.15f), RoundedCornerShape(17.dp))
                            .clickable { onChange(settings.copy(accent = accent)) },
                    )
                }
            }
        }
        item("cover") {
            ProfileTitle(R.string.appearance_player)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CoverStyle.entries.forEach { style ->
                    NeonChoice(
                        text = stringResource(
                            when (style) {
                                CoverStyle.VINYL -> R.string.appearance_vinyl
                                CoverStyle.SQUARE -> R.string.appearance_square
                                CoverStyle.FLOATING -> R.string.appearance_floating
                            },
                        ),
                        selected = settings.coverStyle == style,
                    ) { onChange(settings.copy(coverStyle = style)) }
                }
            }
        }
        item("density") {
            ProfileTitle(R.string.density)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NeonChoice(stringResource(R.string.density_comfortable), settings.density == DensityStyle.COMFORTABLE) {
                    onChange(settings.copy(density = DensityStyle.COMFORTABLE))
                }
                NeonChoice(stringResource(R.string.density_compact), settings.density == DensityStyle.COMPACT) {
                    onChange(settings.copy(density = DensityStyle.COMPACT))
                }
            }
        }
        item("motion") {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.045f)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.appearance_motion), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.appearance_motion_help), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(settings.motion, onCheckedChange = { onChange(settings.copy(motion = it)) })
            }
        }
    }
    if (editName) {
        AlertDialog(
            onDismissRequest = { editName = false },
            title = { Text(stringResource(R.string.profile_edit_name)) },
            text = {
                TextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.profile_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        profileStore.saveName(name)
                        profile = profileStore.snapshot()
                        editName = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editName = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    availableUpdate?.let { release ->
        AlertDialog(
            onDismissRequest = { if (!downloadingUpdate) availableUpdate = null },
            title = { Text(stringResource(R.string.app_update_available, release.version)) },
            text = {
                Column {
                    Text(release.notes.ifBlank { stringResource(R.string.app_update_body) })
                    if (downloadingUpdate) {
                        CircularProgressIndicator(Modifier.padding(top = 16.dp).size(30.dp), strokeWidth = 3.dp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloadingUpdate,
                    onClick = {
                        downloadingUpdate = true
                        scope.launch {
                            try {
                                val apk = updater.download(release)
                                downloadedApk = apk
                                when (val result = updater.install(apk)) {
                                    is UpdateDownloadResult.Ready -> availableUpdate = null
                                    is UpdateDownloadResult.PermissionRequired -> {
                                        availableUpdate = null
                                        updatePermissionIntent = result.settingsIntent
                                    }
                                }
                            } catch (error: Exception) {
                                android.util.Log.e("SphereMusic", "Update download failed", error)
                                updateMessage = R.string.app_update_download_error
                            } finally {
                                downloadingUpdate = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.app_update_download)) }
            },
            dismissButton = {
                TextButton(
                    enabled = !downloadingUpdate,
                    onClick = { availableUpdate = null },
                ) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    updatePermissionIntent?.let { intent ->
        AlertDialog(
            onDismissRequest = { updatePermissionIntent = null },
            title = { Text(stringResource(R.string.app_update_permission_title)) },
            text = { Text(stringResource(R.string.app_update_permission_body)) },
            confirmButton = {
                TextButton(onClick = {
                    unknownSources.launch(intent)
                }) { Text(stringResource(R.string.app_update_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { updatePermissionIntent = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun WrappedCard(profile: ProfileSnapshot, settings: VisualSettings) {
    val minutes = profile.listenedMs / 60_000
    val listeningLabel = if (profile.listenedMs in 1 until 60_000) stringResource(R.string.profile_less_than_minute)
        else stringResource(R.string.profile_minutes, minutes)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(settings.accent.primary, settings.accent.secondary, settings.accent.background)))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = settings.accent.background)
            Text(
                stringResource(R.string.profile_wrapped_title),
                Modifier.padding(start = 8.dp),
                color = settings.accent.background,
                fontWeight = FontWeight.Black,
            )
        }
        Text(
            listeningLabel,
            Modifier.padding(top = 15.dp),
            color = settings.accent.background,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            stringResource(R.string.profile_listened),
            color = settings.accent.background.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WrappedMetric(
                Modifier.weight(1f),
                stringResource(R.string.profile_top_song),
                profile.topTrack?.title ?: stringResource(R.string.profile_no_data),
                Icons.Rounded.MusicNote,
                settings,
            )
            WrappedMetric(
                Modifier.weight(1f),
                stringResource(R.string.profile_top_artist),
                profile.topArtist ?: stringResource(R.string.profile_no_data),
                Icons.Rounded.Person,
                settings,
            )
        }
    }
}

@Composable
private fun WrappedMetric(
    modifier: Modifier,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    settings: VisualSettings,
) {
    Column(
        modifier.clip(RoundedCornerShape(17.dp))
            .background(settings.accent.background.copy(alpha = 0.2f))
            .padding(13.dp),
    ) {
        Icon(icon, null, tint = settings.accent.background, modifier = Modifier.size(18.dp))
        Text(
            label,
            Modifier.padding(top = 8.dp),
            color = settings.accent.background.copy(alpha = 0.68f),
            style = MaterialTheme.typography.labelSmall,
        )
        Text(
            value,
            color = settings.accent.background,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NeonStat(modifier: Modifier, count: Int, label: String) {
    Column(
        modifier.height(74.dp).clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .padding(13.dp),
    ) {
        Text(count.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
        Text(label, color = SphereMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ProfileTitle(title: Int) {
    Text(stringResource(title), Modifier.padding(bottom = 9.dp), fontWeight = FontWeight.Bold)
}

@Composable
private fun NeonChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        Modifier.clip(RoundedCornerShape(15.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.045f))
            .border(1.dp, if (selected) Color.Transparent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp),
        color = if (selected) MaterialTheme.colorScheme.background else SphereMuted,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
}
