package com.spheremusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spheremusic.app.R
import com.spheremusic.app.data.Playlist
import com.spheremusic.app.data.Song
import com.spheremusic.app.data.musicStyle
import com.spheremusic.app.data.defaultMusicStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun NeonHome(
    songs: List<Song>,
    playlists: List<Playlist>,
    favorites: Set<Long>,
    onPlay: (Song) -> Unit,
    onFavorite: (Song) -> Unit,
    onExplore: () -> Unit,
    onStyle: (String) -> Unit,
    onArtist: (String) -> Unit,
    onCollections: () -> Unit,
    onPlaylist: (Playlist) -> Unit,
) {
    val visual = LocalVisualSettings.current
    val heroSongs = remember(songs) {
        val withArtwork = songs.filter { it.artworkUri != null }
        (if (withArtwork.isNotEmpty()) withArtwork else songs).take(12)
    }
    var featuredIndex by remember(heroSongs) { mutableIntStateOf(0) }
    LaunchedEffect(heroSongs, visual.motion) {
        if (!visual.motion || heroSongs.size < 2) return@LaunchedEffect
        while (isActive) {
            delay(8_000)
            featuredIndex = (featuredIndex + 1) % heroSongs.size
        }
    }
    val featured = heroSongs.getOrNull(featuredIndex)
    val songsByStyle = songs.groupBy { musicStyle(it.genre) }
    val customStyles = songsByStyle.keys - defaultMusicStyles.toSet()
    val styleNames = (defaultMusicStyles + customStyles.sorted())
        .filter { songsByStyle[it].orEmpty().isNotEmpty() }
    val styles = styleNames.map { it to songsByStyle[it].orEmpty() }
    val artists = remember(songs) {
        songs.groupBy { it.artist.trim().lowercase() }
            .mapNotNull { (_, artistSongs) ->
                artistSongs.firstOrNull { it.artist.isNotBlank() }?.let { song ->
                    song.artist to artistSongs
                }
            }
            .sortedWith(compareByDescending<Pair<String, List<Song>>> { it.second.size }.thenBy { it.first.lowercase() })
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (featured != null) item("hero") {
            Box(
                Modifier.fillMaxWidth().height(226.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(visual.accent.primary, visual.accent.secondary)))
                    .padding(20.dp),
            ) {
                Box(Modifier.align(Alignment.TopEnd).size(146.dp).rotate(4f).clip(RoundedCornerShape(24.dp))) {
                    Crossfade(
                        targetState = featured,
                        label = "hero-artwork",
                    ) { song ->
                        Artwork(song, Modifier.fillMaxSize(), RoundedCornerShape(24.dp))
                    }
                }
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
                    Text(
                        stringResource(R.string.neon_hero_title),
                        Modifier.width(175.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = visual.accent.background,
                    )
                    Text(
                        stringResource(R.string.neon_hero_body, songs.size),
                        Modifier.width(195.dp).padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = visual.accent.background.copy(alpha = 0.75f),
                    )
                    Row(
                        Modifier.padding(top = 13.dp).clip(CircleShape)
                            .background(visual.accent.background)
                            .clickable { onPlay(featured) }
                            .padding(horizontal = 17.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp), tint = visual.accent.primary)
                        Text(
                            stringResource(R.string.play),
                            Modifier.padding(start = 5.dp),
                            color = visual.accent.primary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        item("recent-title") {
            NeonSectionTitle(stringResource(R.string.neon_explore_style), stringResource(R.string.see_all), onExplore)
        }
        item("recent") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                items(styles, key = { it.first }) { (style, styleSongs) ->
                    NeonStyleCard(style, styleSongs) { onStyle(style) }
                }
            }
        }
        if (artists.isNotEmpty()) {
            item("artists-title") {
                NeonSectionTitle(stringResource(R.string.artists), stringResource(R.string.see_all), onExplore)
            }
            item("artists") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(artists, key = { it.first.lowercase() }) { (artist, artistSongs) ->
                        NeonArtistCard(artist, artistSongs) { onArtist(artist) }
                    }
                }
            }
        }
        if (playlists.isNotEmpty()) {
            item("collections") {
                val songsById = songs.associateBy { it.id }
                NeonSectionTitle(stringResource(R.string.collections), stringResource(R.string.see_all), onCollections)
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        val song = playlist.songIds.firstNotNullOfOrNull(songsById::get)
                        Column(Modifier.width(150.dp).clickable { onPlaylist(playlist) }) {
                            Artwork(song, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(22.dp))
                            Text(playlist.name, Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                stringResource(R.string.playlist_tracks_count, playlist.songIds.size),
                                color = SphereMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                    }
                }
            }
        }
        if (songs.size > 1) item("night") {
            val song = songs[(songs.size - 1) / 2]
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                    .padding(13.dp)
                    .clickable { onPlay(song) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song, Modifier.size(118.dp), RoundedCornerShape(19.dp))
                Column(Modifier.weight(1f).padding(start = 15.dp)) {
                    Text(stringResource(R.string.collection), color = visual.accent.primary, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
                    Text(stringResource(R.string.night_mix), Modifier.padding(top = 7.dp), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(R.string.night_mix_subtitle), Modifier.padding(top = 5.dp), color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun NeonArtistCard(
    artist: String,
    songs: List<Song>,
    onClick: () -> Unit,
) {
    val width = if (LocalVisualSettings.current.density == DensityStyle.COMPACT) 112.dp else 126.dp
    Column(
        Modifier.width(width).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(
            songs.firstOrNull { it.artworkUri != null } ?: songs.firstOrNull(),
            Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape),
        )
        Text(
            artist,
            Modifier.padding(top = 9.dp),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            pluralStringResource(R.plurals.artist_song_count, songs.size, songs.size),
            color = SphereMuted,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun NeonStyleCard(
    style: String,
    songs: List<Song>,
    onClick: () -> Unit,
) {
    val width = if (LocalVisualSettings.current.density == DensityStyle.COMPACT) 126.dp else 140.dp
    Column(
        Modifier.width(width).clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(9.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Artwork(songs.firstOrNull(), Modifier.fillMaxSize(), RoundedCornerShape(16.dp))
            Box(
                Modifier.align(Alignment.BottomEnd).padding(7.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    songs.size.toString(),
                    color = MaterialTheme.colorScheme.background,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(style, Modifier.padding(top = 9.dp), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            songs.map(Song::artist).distinct().take(2).joinToString(" · "),
            color = SphereMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun NeonTrackCard(
    song: Song,
    favorite: Boolean,
    onPlay: (Song) -> Unit,
    onFavorite: (Song) -> Unit,
) {
    Column(Modifier.width(if (LocalVisualSettings.current.density == DensityStyle.COMPACT) 98.dp else 112.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Artwork(song, Modifier.fillMaxSize().clickable { onPlay(song) }, RoundedCornerShape(19.dp))
            IconButton(
                { onFavorite(song) },
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(27.dp).background(Color.Black.copy(alpha = 0.68f), CircleShape),
            ) {
                Icon(
                    if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    Modifier.size(15.dp),
                    tint = if (favorite) MaterialTheme.colorScheme.primary else Color.White,
                )
            }
        }
        Text(song.title, Modifier.padding(top = 7.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, color = SphereMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun NeonSectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(action, color = SphereMuted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.clickable(onClick = onAction))
    }
}
