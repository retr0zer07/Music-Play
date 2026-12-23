package com.spheremusic.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spheremusic.app.R
import com.spheremusic.app.data.Playlist
import com.spheremusic.app.data.Song
import kotlin.math.sin

@Composable
internal fun PremiumDashboard(
    songs: List<Song>,
    favorites: Set<Long>,
    playlists: List<Playlist>,
    current: Song?,
    search: String,
    onSearch: (String) -> Unit,
    onAppearance: () -> Unit,
    onPlay: (Song) -> Unit,
    onFavoriteLibrary: () -> Unit,
    onPlaylistLibrary: () -> Unit,
    onPlaylist: (Playlist) -> Unit,
) {
    val visual = LocalVisualSettings.current
    val shape = visual.surfaceShape(24)
    val recent = songs.take(8)
    val artists = recent.groupBy { it.artist }.entries.take(4)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item("header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(visual.surfaceShape(14))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Equalizer, null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("SPHERE", style = MaterialTheme.typography.titleMedium, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.dashboard_audio), color = visual.accent.secondary, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = {}) { Icon(Icons.Rounded.NotificationsNone, stringResource(R.string.notifications)) }
                IconButton(onAppearance) { Icon(Icons.Rounded.Palette, stringResource(R.string.appearance)) }
            }
        }
        item("search") {
            TextField(
                value = search,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search), color = SphereMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {}) { Icon(Icons.Rounded.Mic, stringResource(R.string.voice_search)) }
                        IconButton(onClick = onAppearance) { Icon(Icons.Rounded.Tune, stringResource(R.string.filters)) }
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.045f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.045f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
        item("greeting") {
            PremiumGreeting(songCount = songs.size, onPlay = { songs.firstOrNull()?.let(onPlay) })
        }
        if (recent.isNotEmpty()) {
            item("recent-title") {
                SectionTitle(R.string.recently_played, R.string.see_all)
            }
            item("recent") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(recent) { song ->
                        RecentCover(song, song.id in favorites) { onPlay(song) }
                    }
                }
            }
        }
        item("editorial") {
            EditorialBanner(current ?: songs.firstOrNull(), onPlay)
        }
        if (artists.isNotEmpty()) {
            item("artists-title") { SectionTitle(R.string.liquid_artists, null) }
            item("artists") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    artists.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { (artist, artistSongs) ->
                                ArtistTile(
                                    Modifier.weight(1f),
                                    artist,
                                    artistSongs.first(),
                                ) { onPlay(artistSongs.first()) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (playlists.isNotEmpty()) {
            item("playlist-title") {
                SectionTitle(R.string.curated_playlists, R.string.see_all, onPlaylistLibrary)
            }
            item("playlists") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(playlists) { playlist ->
                        val song = playlist.songIds.firstNotNullOfOrNull { id -> songs.firstOrNull { it.id == id } }
                        PlaylistCover(playlist, song) { onPlaylist(playlist) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumGreeting(songCount: Int, onPlay: () -> Unit) {
    val visual = LocalVisualSettings.current
    Row(
        Modifier.fillMaxWidth().clip(visual.surfaceShape(28))
            .background(
                Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.025f), visual.accent.primary.copy(alpha = 0.16f)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), visual.surfaceShape(28))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(R.string.good_evening), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.dashboard_subtitle, songCount), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
        }
        Box(
            Modifier.size(46.dp).clip(visual.surfaceShape(99))
                .background(MaterialTheme.colorScheme.secondary).clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, stringResource(R.string.play), tint = visual.accent.background)
        }
    }
}

@Composable
private fun SectionTitle(title: Int, action: Int?, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (action != null) {
            Text(stringResource(action), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clickable(onClick = onAction))
        }
    }
}

@Composable
private fun RecentCover(song: Song, favorite: Boolean, onClick: () -> Unit) {
    val shape = LocalVisualSettings.current.surfaceShape(15)
    Column(Modifier.width(116.dp).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Artwork(song, Modifier.width(116.dp).aspectRatio(1f), shape)
        Text(song.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, style = MaterialTheme.typography.bodySmall, color = SphereMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EditorialBanner(song: Song?, onPlay: (Song) -> Unit) {
    val visual = LocalVisualSettings.current
    Box(
        Modifier.fillMaxWidth().height(155.dp).clip(visual.surfaceShape(28))
            .background(Brush.linearGradient(listOf(visual.accent.primary.copy(alpha = 0.24f), visual.accent.background)))
            .border(1.dp, visual.accent.primary.copy(alpha = 0.3f), visual.surfaceShape(28))
            .clickable(enabled = song != null) { song?.let(onPlay) }
            .padding(20.dp),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(9) { index ->
                val phase = index / 8f
                drawLine(
                    visual.accent.primary.copy(alpha = 0.12f),
                    Offset(0f, size.height * phase),
                    Offset(size.width, size.height * (0.5f + 0.45f * sin(phase * 7f))),
                    1.dp.toPx(),
                )
            }
        }
        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.curated_for_you), color = visual.accent.secondary, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.night_mix), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.night_mix_subtitle), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
            }
            Text(stringResource(R.string.hires_audio), color = visual.accent.secondary, style = MaterialTheme.typography.labelSmall)
        }
        if (song != null) {
            Artwork(song, Modifier.align(Alignment.BottomEnd).width(86.dp).aspectRatio(1f), visual.surfaceShape(16))
        }
    }
}

@Composable
private fun ArtistTile(modifier: Modifier, artist: String, song: Song, onClick: () -> Unit) {
    Row(
        modifier.height(74.dp).clip(LocalVisualSettings.current.surfaceShape(18))
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), LocalVisualSettings.current.surfaceShape(18))
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(song, Modifier.size(48.dp), LocalVisualSettings.current.surfaceShape(13))
        Text(artist, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaylistCover(playlist: Playlist, song: Song?, onClick: () -> Unit) {
    Column(Modifier.width(160.dp).clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Artwork(song, Modifier.fillMaxWidth().aspectRatio(1f), LocalVisualSettings.current.surfaceShape(20))
        Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
