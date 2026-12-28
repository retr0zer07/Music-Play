package com.spheremusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.media3.common.Player
import com.spheremusic.app.MusicState
import com.spheremusic.app.R
import com.spheremusic.app.data.Song
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(
    state: MusicState,
    snackbar: SnackbarHostState,
    onClose: () -> Unit,
    onFavorite: (Song) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onQueuePlay: (Int) -> Unit,
    onLinkLyrics: (Song) -> Unit,
    onQueueMove: (Long, Long) -> Unit = { _, _ -> },
    onLyricsFolder: () -> Unit = {},
    onSongActions: (Song) -> Unit = {},
    onSearchLyrics: (Song) -> Unit = {},
    playbackPosition: () -> Long = { state.positionMs },
) {
    val song = state.current ?: return
    val onlineMetadata = rememberOnlineMetadata(song)
    val visualSettings = LocalVisualSettings.current
    val accent = visualSettings.accent.primary
    val secondary = visualSettings.accent.secondary
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var equalizerOpen by rememberSaveable { mutableStateOf(false) }
    var dragPosition by remember(song.id) { mutableStateOf<Float?>(null) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lyrics = state.lyrics
    val lyricsSurface = lerp(LocalArtworkBackground.current, SphereElevated, 0.7f)
    val currentPosition = rememberUpdatedState(playbackPosition)
    // Only the active lyric index invalidates this screen; the progress row reads position on its own.
    val active by remember(lyrics) { derivedStateOf { lyrics?.activeIndex(currentPosition.value()) ?: -1 } }
    LaunchedEffect(song.id) { list.scrollToItem(0) }
    LaunchedEffect(song.id, active) {
        // Follow timed lyrics only after the listener scrolls into them, never pull them off the cover.
        if (!queueOpen && active >= 0 && list.firstVisibleItemIndex >= 1 && !list.isScrollInProgress) {
            list.animateScrollToItem(2 + (active - 1).coerceAtLeast(0))
        }
    }
    Dialog(
        onDismissRequest = { if (queueOpen) queueOpen = false else onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = checkNotNull(view.parent as? DialogWindowProvider).window
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            window.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.rgb(14, 16, 20)))
            window.hideStatusBar()
            val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { focused ->
                if (focused) window.hideStatusBar()
            }
            view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
            onDispose {
                if (view.viewTreeObserver.isAlive) view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
        Scaffold(
            containerColor = LocalArtworkBackground.current,
            contentColor = MaterialTheme.colorScheme.onSurface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Column(
                Modifier.fillMaxSize()
                    .background(visualSettings.accent.background)
                    .padding(padding).padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 24.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (queueOpen) queueOpen = false else onClose() }) {
                        Icon(
                            if (queueOpen) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.ExpandMore,
                            stringResource(if (queueOpen) R.string.close_queue else R.string.close_player),
                        )
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(if (queueOpen) R.string.queue else R.string.now_playing),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp, color = SphereMuted,
                        )
                        Text(stringResource(if (song.isOnline) R.string.explore_streaming else R.string.local_playback),
                            style = MaterialTheme.typography.labelSmall, color = accent,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton({ onSongActions(song) }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.song_actions, song.title))
                    }
                }
                if (queueOpen) {
                    QueuePanel(
                        state, Modifier.weight(1f), { onQueuePlay(it); queueOpen = false },
                        onQueueMove, onFavorite, onSongActions,
                    )
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(onlineMetadata?.title ?: song.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium)
                        IconButton(onToggle) {
                            Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                stringResource(if (state.playing) R.string.pause else R.string.play), tint = secondary)
                        }
                        IconButton(onNext) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.next)) }
                    }
                } else BoxWithConstraints(Modifier.weight(1f)) {
                    val viewportHeight = maxHeight
                    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 28.dp)) {
                        item(key = "cover") {
                            NeonPlayerStage(
                                state = state,
                                song = song,
                                title = onlineMetadata?.title ?: song.title,
                                artist = onlineMetadata?.artist ?: song.artist,
                                viewportHeight = viewportHeight,
                                visualSettings = visualSettings,
                                dragPosition = dragPosition,
                                playbackPosition = playbackPosition,
                                onDrag = { dragPosition = it },
                                onDragFinished = {
                                    dragPosition?.let { onSeek(it.toLong()) }
                                    dragPosition = null
                                },
                                onFavorite = { onFavorite(song) },
                                onToggle = onToggle,
                                onPrevious = onPrevious,
                                onNext = onNext,
                                onShuffle = onShuffle,
                                onRepeat = onRepeat,
                                onEqualizer = { equalizerOpen = true },
                                onLyrics = { scope.launch { list.animateScrollToItem(1) } },
                                onQueue = { queueOpen = true },
                            )
                        }
                        item(key = "lyrics-header") {
                            Text(
                                stringResource(R.string.lyrics),
                                Modifier.fillMaxWidth().clip(
                                    if (visualSettings.surfaceStyle == SurfaceStyle.SOFT) {
                                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                                    } else {
                                        CutCornerShape(topStart = 18.dp, topEnd = 18.dp)
                                    },
                                )
                                    .background(lyricsSurface).padding(20.dp).semantics { heading() },
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                            )
                        }

                        @Composable
                        fun PremiumPlayerStage(
                            state: MusicState,
                            song: Song,
                            title: String,
                            artist: String,
                            viewportHeight: androidx.compose.ui.unit.Dp,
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
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        stringResource(R.string.premium_audio),
                                        Modifier.border(1.dp, visualSettings.accent.secondary.copy(alpha = 0.5f), visualSettings.surfaceShape(99))
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                        color = visualSettings.accent.secondary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    )
                                }
                                Box(
                                    Modifier.size(artworkSide).clip(shape)
                                        .border(1.dp, visualSettings.accent.primary.copy(alpha = 0.45f), shape)
                                        .background(visualSettings.accent.background),
                                ) {
                                    PlayerArtwork(song, state.playing, Modifier.fillMaxSize())
                                    Box(
                                        Modifier.fillMaxSize().background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                                            ),
                                        ),
                                    )
                                    Column(
                                        Modifier.align(Alignment.BottomStart).padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(title.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, maxLines = 1)
                                        Text(artist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                AudioWaveform(state.playing, visualSettings, Modifier.fillMaxWidth().height(66.dp))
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
                                PlayerProgress(
                                    position = playbackPosition,
                                    durationMs = state.durationMs,
                                    playing = state.playing,
                                    dragPosition = dragPosition,
                                    onDrag = onDrag,
                                    onDragFinished = onDragFinished,
                                )
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onShuffle) {
                                        Icon(Icons.Rounded.Shuffle, stringResource(R.string.shuffle_all),
                                            tint = if (state.shuffle) visualSettings.accent.secondary else SphereMuted)
                                    }
                                    IconButton(onPrevious) { Icon(Icons.Rounded.SkipPrevious, null, Modifier.size(34.dp)) }
                                    IconButton(onToggle, Modifier.size(76.dp).clip(visualSettings.surfaceShape(99))
                                        .background(Brush.radialGradient(listOf(visualSettings.accent.secondary, visualSettings.accent.primary)))) {
                                        Icon(
                                            if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            stringResource(if (state.playing) R.string.pause else R.string.play),
                                            Modifier.size(38.dp),
                                            tint = visualSettings.accent.background,
                                        )
                                    }
                                    IconButton(onNext) { Icon(Icons.Rounded.SkipNext, null, Modifier.size(34.dp)) }
                                    IconButton(onRepeat) {
                                        Icon(
                                            if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                            stringResource(R.string.repeat_all),
                                            tint = if (state.repeat != Player.REPEAT_MODE_OFF) visualSettings.accent.secondary else SphereMuted,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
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
                        fun AudioWaveform(playing: Boolean, visual: VisualSettings, modifier: Modifier) {
                            Canvas(modifier) {
                                val center = size.height / 2
                                val count = 34
                                val width = size.width / count
                                for (index in 0 until count) {
                                    val phase = (index.toFloat() / count) * Math.PI.toFloat() * 2
                                    val amplitude = if (playing) 0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin(phase * 1.7f)) else 0.22f
                                    val x = index * width + width / 2
                                    val half = size.height * amplitude / 2
                                    drawLine(
                                        Brush.horizontalGradient(listOf(visual.accent.primary, visual.accent.secondary)),
                                        androidx.compose.ui.geometry.Offset(x, center - half),
                                        androidx.compose.ui.geometry.Offset(x, center + half),
                                        2.dp.toPx(),
                                    )
                                }
                            }
                        }
                        when {
                            state.lyricsLoading -> item(key = "lyrics-loading") {
                                Box(Modifier.fillMaxWidth().height(160.dp).background(lyricsSurface),
                                    contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            }
                            lyrics == null && song.isOnline -> item(key = "lyrics-online") {
                                EmptyState(R.string.no_lyrics, null, Modifier.background(lyricsSurface))
                            }
                            lyrics == null -> item(key = "lyrics-setup") {
                                Column(
                                    Modifier.fillMaxWidth().background(lyricsSurface).padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    EmptyState(R.string.no_lyrics, R.string.no_lyrics_body)
                                    Text(stringResource(R.string.lyrics_auto_help), color = SphereMuted,
                                        style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton({ onLinkLyrics(song) }, Modifier.padding(vertical = 8.dp)) {
                                        Text(stringResource(R.string.link_lyrics), style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(onLyricsFolder) {
                                        Text(stringResource(if (state.lyricsFolder == null) R.string.lyrics_folder else R.string.lyrics_folder_change),
                                            style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton({ onSearchLyrics(song) }, Modifier.padding(top = 8.dp)) {
                                        Text(stringResource(R.string.search_lyrics), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            else -> itemsIndexed(lyrics.lines, key = { index, _ -> "lyric-$index" }) { index, line ->
                                Text(
                                    line.text.ifBlank { "♪" },
                                    Modifier.fillMaxWidth().background(lyricsSurface)
                                        .clickable(enabled = lyrics.synchronized) { onSeek(line.timeMs) }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    fontSize = 25.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                                    color = if (index == active || !lyrics.synchronized) MaterialTheme.colorScheme.onSurface
                                        else SphereMuted.copy(alpha = 0.75f),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (equalizerOpen) EqualizerDialog { equalizerOpen = false }
    }
}

@Composable
internal fun PlayerArtwork(song: Song, playing: Boolean, modifier: Modifier) {
    val visualSettings = LocalVisualSettings.current
    val squareShape = visualSettings.surfaceShape(24, true)
    when (visualSettings.coverStyle) {
        CoverStyle.VINYL -> RecordArtwork(song, playing, modifier)
        CoverStyle.SQUARE -> Artwork(
            song,
            modifier.padding(10.dp).graphicsLayer {
                shadowElevation = 22.dp.toPx()
                shape = squareShape
                clip = true
            },
            squareShape,
        )
        CoverStyle.FLOATING -> Box(
            modifier.padding(16.dp)
                .graphicsLayer {
                    shadowElevation = 24.dp.toPx()
                },
        ) {
            Artwork(
                song,
                Modifier.fillMaxSize(0.82f).align(Alignment.CenterStart)
                    .graphicsLayer {
                        rotationZ = -8f
                        translationY = 8.dp.toPx()
                        alpha = 0.58f
                    },
                CutCornerShape(22.dp),
            )
            Artwork(
                song,
                Modifier.fillMaxSize(0.86f).align(Alignment.CenterEnd)
                    .graphicsLayer { rotationZ = 5f },
                CutCornerShape(22.dp),
            )
        }
    }
}

@Composable
internal fun PlayerProgress(
    position: () -> Long,
    durationMs: Long,
    playing: Boolean,
    dragPosition: Float?,
    onDrag: (Float) -> Unit,
    onDragFinished: () -> Unit,
) {
    val positionMs = position()
    val seekDescription = stringResource(R.string.seek)
    PlaybackSeekBar(
        value = dragPosition ?: positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
        onValueChange = onDrag,
        onValueChangeFinished = onDragFinished,
        valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
        enabled = durationMs > 0,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = seekDescription },
        playing = playing,
    )
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(dragPosition?.toLong() ?: positionMs), color = SphereMuted, style = MaterialTheme.typography.labelSmall)
        Text(formatTime(durationMs), color = SphereMuted, style = MaterialTheme.typography.labelSmall)
    }
}
