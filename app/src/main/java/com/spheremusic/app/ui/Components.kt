package com.spheremusic.app.ui

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spheremusic.app.R
import com.spheremusic.app.data.Song
import com.spheremusic.app.data.OnlineMetadata
import com.spheremusic.app.data.OnlineMetadataClient
import java.io.IOException
import java.util.Locale

private val artworkPalettes = listOf(
    listOf(Color(0xFF7964AE), Color(0xFF26213D)),
    listOf(Color(0xFF43958D), Color(0xFF172E38)),
    listOf(Color(0xFFBF8071), Color(0xFF3C263D)),
    listOf(Color(0xFF6D86B8), Color(0xFF232B42)),
)

fun formatTime(milliseconds: Long): String {
    val total = milliseconds.coerceAtLeast(0) / 1_000
    return if (total >= 3_600) {
        String.format(Locale.ROOT, "%d:%02d:%02d", total / 3_600, total / 60 % 60, total % 60)
    } else {
        String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60)
    }
}

@Composable
fun Artwork(song: Song?, modifier: Modifier = Modifier, shape: Shape? = null) {
    val settings = LocalVisualSettings.current
    val artworkShape = shape ?: settings.surfaceShape(
        if (settings.coverStyle == CoverStyle.SQUARE) 4 else 14,
        true,
    )
    val palette = artworkPalettes[Math.floorMod(song?.albumId ?: 0L, artworkPalettes.size.toLong()).toInt()]
    val brush = remember(palette) { Brush.linearGradient(palette) }
    var failed by remember(song?.artworkUri) { mutableStateOf(false) }
    var loaded by remember(song?.artworkUri) { mutableStateOf(false) }
    val online = rememberOnlineMetadata(
        song,
        LocalVisualSettings.current.onlineMetadata && failed,
    )
    val artworkUri = if (failed) online?.artworkUri else song?.artworkUri
    val description = stringResource(R.string.cover_description, song?.album.orEmpty())
    Box(modifier.semantics { contentDescription = description }.clip(artworkShape)
        .background(brush), contentAlignment = Alignment.Center) {
        if (!loaded) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension
                for (ring in 1..4) {
                    drawCircle(
                        Color.White.copy(alpha = 0.10f), radius * ring / 8,
                        Offset(size.width * 0.62f, size.height * 0.42f), style = Stroke(radius * 0.004f),
                    )
                }
                drawLine(
                    Color.White.copy(alpha = 0.12f),
                    Offset(0f, size.height * 0.85f), Offset(size.width, size.height * 0.2f),
                    strokeWidth = radius * 0.10f,
                )
            }
            Icon(Icons.Rounded.MusicNote, null, Modifier.fillMaxSize(0.34f), tint = Color.White.copy(alpha = 0.8f))
        }
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = {
                    Log.d("SphereMusic", "Artwork unavailable", it.result.throwable)
                    failed = true
                    loaded = false
                },
            )
        }
    }

}

@Composable
internal fun rememberOnlineMetadata(
    song: Song?,
    enabled: Boolean = LocalVisualSettings.current.onlineMetadata,
): OnlineMetadata? {
    val context = LocalContext.current
    var metadata by remember(song?.id, enabled) { mutableStateOf<OnlineMetadata?>(null) }
    LaunchedEffect(song?.id, enabled) {
        if (song == null || !enabled) {
            metadata = null
            return@LaunchedEffect
        }
        metadata = try {
            OnlineMetadataClient.lookup(context, song)
        } catch (error: IOException) {
            Log.w("SphereMusic", "Online metadata unavailable", error)
            null
        } catch (error: IllegalArgumentException) {
            Log.w("SphereMusic", "Invalid online metadata response", error)
            null
        } catch (error: IllegalStateException) {
            Log.w("SphereMusic", "Unexpected online metadata response", error)
            null
        }
    }
    return metadata
}

@Composable
fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    val accent = LocalVisualSettings.current.accent.primary
    IconButton(onClick) {
        Icon(
            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add),
            tint = if (favorite) accent else SphereMuted,
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun SongRow(
    song: Song, favorite: Boolean, selected: Boolean, onPlay: () -> Unit,
    onFavorite: () -> Unit, onMore: (() -> Unit)? = null, playing: Boolean = false,
    batchSelected: Boolean? = null, onLongPress: (() -> Unit)? = null,
) {
    val accent = LocalVisualSettings.current.accent.primary
    Row(
        Modifier.fillMaxWidth()
            .background(if (batchSelected == true || selected) accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (batchSelected == true) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.06f),
                shape = LocalVisualSettings.current.surfaceShape(12, true),
            )
            .combinedClickable(onClick = onPlay, onLongClick = onLongPress)
            .semantics { if (batchSelected != null) this.selected = batchSelected }
            .padding(start = 8.dp, top = 9.dp, bottom = 9.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp)) {
            Artwork(song, Modifier.fillMaxSize(), LocalVisualSettings.current.surfaceShape(8, true))
            if (batchSelected != null) Checkbox(
                batchSelected, null,
                Modifier.align(Alignment.BottomEnd).size(24.dp)
                    .background(SphereSurface, LocalVisualSettings.current.surfaceShape(8)),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            )
            Text(song.artist, color = SphereMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) PlaybackEqualizer(playing, song, Modifier.size(22.dp))
        else Text(formatTime(song.durationMs), color = SphereMuted, style = MaterialTheme.typography.labelSmall)
        if (batchSelected == null) FavoriteButton(favorite, onFavorite)
        if (onMore != null && batchSelected == null) IconButton(onMore) {
            Icon(Icons.Rounded.MoreVert, stringResource(R.string.song_actions, song.title))
        }
    }
}
