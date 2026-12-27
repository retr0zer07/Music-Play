package com.spheremusic.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.spheremusic.app.data.AppUpdater
import com.spheremusic.app.data.ProfileSnapshot
import com.spheremusic.app.data.ProfileStore
import com.spheremusic.app.data.UpdateDownloadResult
import com.spheremusic.app.data.UpdateServiceState
import com.spheremusic.app.update.UpdateService
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun NeonProfile(
    settings: VisualSettings,
    songCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    val updater = remember(context) { AppUpdater(context.applicationContext) }
    val updateStatus by UpdateServiceState.status.collectAsStateWithLifecycle()
    val profileStore = remember(context) { ProfileStore(context) }
    var profile by remember { mutableStateOf(profileStore.snapshot()) }
    var editName by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(profile.name) }
    var photoError by remember { mutableStateOf(false) }
    var updatePermissionIntent by remember { mutableStateOf<Intent?>(null) }
    var listeningRanking by remember { mutableStateOf(false) }
    var updateDialogDismissed by remember { mutableStateOf(false) }
    val requestNotificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        UpdateService.check(context)
    }
    val unknownSources = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        updateStatus.downloadedApk?.let { apk ->
            updatePermissionIntent = null
            when (val result = updater.install(apk)) {
                is UpdateDownloadResult.Ready -> UpdateServiceState.clearRelease()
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
    LaunchedEffect(updateStatus.release?.version) {
        if (updateStatus.release != null) updateDialogDismissed = false
    }
    LaunchedEffect(updateStatus.downloadedApk) {
        val apk = updateStatus.downloadedApk ?: return@LaunchedEffect
        when (val result = updater.install(apk)) {
            is UpdateDownloadResult.Ready -> UpdateServiceState.clearRelease()
            is UpdateDownloadResult.PermissionRequired -> {
                UpdateServiceState.update { it.copy(release = null) }
                updatePermissionIntent = result.settingsIntent
            }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item("profile") {
            ProfileHero(
                profile,
                settings,
                {
                    selectPhoto.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                {
                    name = profile.name
                    editName = true
                },
                { listeningRanking = true },
            )
            if (photoError) {
                Text(
                    stringResource(R.string.profile_photo_error),
                    Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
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
                    if (updateStatus.checking || updateStatus.downloading) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                    } else {
                        Button(onClick = {
                            updateDialogDismissed = false
                            UpdateServiceState.clearRelease()
                            if (
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                UpdateService.check(context)
                            }
                        }) {
                            Text(stringResource(R.string.app_update_check))
                        }
                    }
                }
                if (updateStatus.checking) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                }
                if (updateStatus.downloading) {
                    if (updateStatus.indeterminate) {
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                    } else {
                        LinearProgressIndicator(
                            progress = { updateStatus.progress / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        )
                    }
                    Text(
                        if (updateStatus.indeterminate) stringResource(R.string.app_update_downloading)
                        else stringResource(R.string.app_update_progress, updateStatus.progress),
                        Modifier.padding(top = 7.dp),
                        color = SphereMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                updateStatus.error?.let {
                    Text(
                        stringResource(it),
                        Modifier.padding(top = 10.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } ?: if (updateStatus.checked && updateStatus.release == null && !updateStatus.checking) {
                    Text(
                        stringResource(R.string.app_update_current),
                        Modifier.padding(top = 10.dp),
                        color = SphereMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else Unit
            }
        }
        item("stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                NeonStat(Modifier.weight(1f), songCount, stringResource(R.string.songs))
                NeonStat(Modifier.weight(1f), favoriteCount, stringResource(R.string.favorites))
                NeonStat(Modifier.weight(1f), playlistCount, stringResource(R.string.playlists))
            }
        }
        item("settings") {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .clickable(onClick = onSettings)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.settings_summary), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Rounded.Settings, stringResource(R.string.settings_open), tint = settings.accent.primary)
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
    if (listeningRanking) {
        AlertDialog(
            onDismissRequest = { listeningRanking = false },
            modifier = Modifier.fillMaxWidth().fillMaxSize(0.88f),
            title = { Text(stringResource(R.string.profile_top_100)) },
            text = {
                if (profile.rankedTracks.isEmpty()) {
                    EmptyState(R.string.profile_no_data, R.string.profile_rank_empty)
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(profile.rankedTracks, key = { _, track -> track.songId }) { index, track ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.045f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${index + 1}",
                                Modifier.width(30.dp),
                                color = settings.accent.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = SphereMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                stringResource(R.string.profile_minutes, track.listenedMs / 60_000),
                                color = SphereMuted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { listeningRanking = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
    updateStatus.release?.takeUnless { updateDialogDismissed || updateStatus.downloading }?.let { release ->
        AlertDialog(
            onDismissRequest = { updateDialogDismissed = true },
            title = { Text(stringResource(R.string.app_update_available, release.version)) },
            text = {
                Column {
                    Text(release.notes.ifBlank { stringResource(R.string.app_update_body) })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateDialogDismissed = true
                        UpdateService.download(context, release)
                    },
                ) { Text(stringResource(R.string.app_update_download)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { updateDialogDismissed = true },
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
private fun ProfileHero(
    profile: ProfileSnapshot,
    settings: VisualSettings,
    onEditPhoto: () -> Unit,
    onEditName: () -> Unit,
    onOpenRanking: () -> Unit,
) {
    val minutes = profile.listenedMs / 60_000
    val listeningLabel = if (profile.listenedMs in 1 until 60_000) stringResource(R.string.profile_less_than_minute)
        else stringResource(R.string.profile_minutes, minutes)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        settings.accent.primary,
                        settings.accent.secondary,
                        settings.accent.background,
                    ),
                ),
            ),
    ) {
        Box(
            Modifier.fillMaxWidth().height(116.dp)
                .background(Color.Black.copy(alpha = 0.08f))
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = settings.accent.background)
                    Text(
                        stringResource(R.string.profile_wrapped_title),
                        Modifier.padding(start = 8.dp),
                        color = settings.accent.background,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .offset(y = (-44).dp)
                .padding(horizontal = 20.dp),
        ) {
            Box(
                Modifier.size(92.dp)
                    .clip(CircleShape)
                    .border(4.dp, settings.accent.background, CircleShape)
                    .background(settings.accent.background),
                contentAlignment = Alignment.Center,
            ) {
                profile.photoUri?.let { photo ->
                    Image(
                        rememberAsyncImagePainter(Uri.parse(photo)),
                        contentDescription = stringResource(R.string.profile_photo),
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } ?: Text(
                    profile.name.firstOrNull()?.uppercase() ?: "S",
                    color = settings.accent.primary,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.headlineLarge,
                )
                IconButton(
                    onClick = onEditPhoto,
                    modifier = Modifier.align(Alignment.BottomEnd).size(34.dp)
                        .background(settings.accent.primary, CircleShape)
                        .border(2.dp, settings.accent.background, CircleShape),
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        stringResource(R.string.profile_edit_photo),
                        Modifier.size(16.dp),
                        tint = settings.accent.background,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.name,
                        color = settings.accent.background,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        stringResource(R.string.profile_body),
                        Modifier.padding(top = 3.dp),
                        color = settings.accent.background.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onEditName) {
                    Icon(Icons.Rounded.Edit, stringResource(R.string.profile_edit_name), tint = settings.accent.background)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenRanking)
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                    Text(
                        listeningLabel,
                        color = settings.accent.background,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        stringResource(R.string.profile_listened),
                        color = settings.accent.background.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        stringResource(R.string.profile_top_100),
                        tint = settings.accent.background,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.profile_top_song),
                        color = settings.accent.background.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        profile.topTrack?.title ?: stringResource(R.string.profile_no_data),
                        color = settings.accent.background,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        profile.topArtist ?: stringResource(R.string.profile_no_data),
                        Modifier.padding(top = 3.dp),
                        color = settings.accent.background.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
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
