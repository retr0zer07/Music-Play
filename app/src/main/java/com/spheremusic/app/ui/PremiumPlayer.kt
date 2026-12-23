package com.spheremusic.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.spheremusic.app.MusicState
import com.spheremusic.app.R
import com.spheremusic.app.data.Song
import kotlin.math.sin

@Composable
internal fun PremiumPlayerStage(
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
    val shape = visualSettings.surfaceShape(if (visualSettings.surfaceStyle == SurfaceStyle.SOFT) 30 else 4, true)
    val artworkSide = (viewportHeight * 0.42f).coerceIn(260.dp, 370.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = (viewportHeight - 20.dp).coerceAtLeast(0.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.premium_audio),
            Modifier.padding(top = 8.dp, bottom = 10.dp)
                .border(1.dp, visualSettings.accent.secondary.copy(alpha = 0.5f), visualSettings.surfaceShape(99))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            color = visualSettings.accent.secondary,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Box(
            Modifier.size(artworkSide).clip(shape)
                .border(1.dp, visualSettings.accent.primary.copy(alpha = 0.45f), shape)
                .background(visualSettings.accent.background),
        ) {
            PlayerArtwork(song, state.playing, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.78f)))))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 1)
                Text(artist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        AudioWaveform(state.playing, visualSettings, Modifier.fillMaxWidth().height(58.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onFavorite) {
                Icon(
                    if (song.id in state.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    stringResource(R.string.favorite_add),
                    tint = if (song.id in state.favorites) visualSettings.accent.primary else SphereMuted,
                )
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(artist, color = SphereMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            IconButton(onEqualizer) { Icon(Icons.Rounded.Equalizer, stringResource(R.string.equalizer), tint = SphereMuted) }
        }
        PlayerProgress(playbackPosition, state.durationMs, state.playing, dragPosition, onDrag, onDragFinished)
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onShuffle) { Icon(Icons.Rounded.Shuffle, stringResource(R.string.shuffle_all), tint = if (state.shuffle) visualSettings.accent.secondary else SphereMuted) }
            IconButton(onPrevious) { Icon(Icons.Rounded.SkipPrevious, null, Modifier.size(34.dp)) }
            IconButton(onToggle, Modifier.size(76.dp).clip(visualSettings.surfaceShape(99))
                .background(Brush.radialGradient(listOf(visualSettings.accent.secondary, visualSettings.accent.primary)))) {
                Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                    Modifier.size(38.dp), tint = visualSettings.accent.background)
            }
            IconButton(onNext) { Icon(Icons.Rounded.SkipNext, null, Modifier.size(34.dp)) }
            IconButton(onRepeat) {
                Icon(if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    stringResource(R.string.repeat_all),
                    tint = if (state.repeat != Player.REPEAT_MODE_OFF) visualSettings.accent.secondary else SphereMuted)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(visualSettings.surfaceShape(24))
                .background(Color.White.copy(alpha = 0.035f)).padding(5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onQueue) { Text(stringResource(R.string.queue_short)) }
            TextButton(onLyrics) { Text(stringResource(R.string.lyrics)) }
            TextButton(onEqualizer) { Text(stringResource(R.string.sound)) }
        }
    }
}

@Composable
internal fun AudioWaveform(playing: Boolean, visual: VisualSettings, modifier: Modifier) {
    Canvas(modifier) {
        val center = size.height / 2
        val count = 34
        val width = size.width / count
        for (index in 0 until count) {
            val phase = index.toFloat() / count * Math.PI.toFloat() * 2f
            val amplitude = if (playing) 0.25f + 0.7f * kotlin.math.abs(sin(phase * 1.7f)) else 0.22f
            val x = index * width + width / 2
            val half = size.height * amplitude / 2
            drawLine(Brush.horizontalGradient(listOf(visual.accent.primary, visual.accent.secondary)),
                Offset(x, center - half), Offset(x, center + half), 2.dp.toPx())
        }
    }
}
