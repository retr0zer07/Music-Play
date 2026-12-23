package com.spheremusic.app.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.spheremusic.app.MusicState
import com.spheremusic.app.R
import com.spheremusic.app.data.Song

@Composable
internal fun NeonPlayerStage(
    state: MusicState,
    song: Song,
    title: String,
    artist: String,
    viewportHeight: Dp,
    visualSettings: VisualSettings,
    dragPosition: Float?,
    playbackPosition: () -> Long,
    onDrag: (Float) -> Unit,
    onDragFinished: () -> Unit,
    onFavorite: () -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onEqualizer: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
) {
    val audioManager = LocalContext.current.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val volume = remember { mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    Column(
        Modifier.fillMaxWidth().heightIn(min = (viewportHeight - 12.dp).coerceAtLeast(0.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayerArtwork(
            song,
            state.playing,
            Modifier.fillMaxWidth().aspectRatio(1f).padding(top = 18.dp, start = 8.dp, end = 8.dp),
        )
        Spacer(Modifier.height(28.dp))
        Text(
            title,
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            artist,
            Modifier.fillMaxWidth().padding(top = 6.dp),
            color = SphereMuted,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        PlayerProgress(
            playbackPosition,
            state.durationMs,
            state.playing,
            dragPosition,
            onDrag,
            onDragFinished,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    stringResource(R.string.shuffle_all),
                    tint = if (state.shuffle) visualSettings.accent.primary else SphereMuted,
                )
            }
            IconButton(onPrevious) { Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.previous), Modifier.size(38.dp)) }
            IconButton(
                onToggle,
                Modifier.size(74.dp).clip(CircleShape).background(visualSettings.accent.primary),
            ) {
                Icon(
                    if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    stringResource(if (state.playing) R.string.pause else R.string.play),
                    Modifier.size(38.dp),
                    tint = Color.Black,
                )
            }
            IconButton(onNext) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.next), Modifier.size(38.dp)) }
            IconButton(onRepeat) {
                Icon(
                    if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    stringResource(R.string.repeat_all),
                    tint = if (state.repeat != Player.REPEAT_MODE_OFF) visualSettings.accent.primary else SphereMuted,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            SimplePlayerAction(
                selected = song.id in state.favorites,
                icon = { if (song.id in state.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder },
                label = stringResource(R.string.favorites),
                onClick = onFavorite,
            )
            SimplePlayerAction(Icons.Rounded.Equalizer, stringResource(R.string.equalizer), onEqualizer)
            SimplePlayerActionLabel(stringResource(R.string.lyrics), onLyrics)
            SimplePlayerActionLabel(stringResource(R.string.queue_short), onQueue)
        }
        Slider(
            value = volume.intValue.toFloat(),
            onValueChange = {
                volume.intValue = it.toInt()
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume.intValue, 0)
            },
            valueRange = 0f..maxVolume.toFloat(),
            steps = (maxVolume - 1).coerceAtLeast(0),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun SimplePlayerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) = SimplePlayerAction(false, { icon }, label, onClick)

@Composable
private fun SimplePlayerAction(
    selected: Boolean,
    icon: () -> androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon(), null, tint = if (selected) MaterialTheme.colorScheme.primary else SphereMuted)
        Text(label, color = SphereMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun SimplePlayerActionLabel(label: String, onClick: () -> Unit) {
    TextButton(onClick) {
        Text(label, color = SphereMuted, style = MaterialTheme.typography.labelSmall)
    }
}
