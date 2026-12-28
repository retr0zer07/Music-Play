package com.spheremusic.app.data

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi

data class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val artworkUri: Uri?,
    val fileName: String = "",
    val dateAddedSeconds: Long = 0,
    val relativePath: String = "",
    val volumeName: String = "",
    val genre: String = "",
) {
    val isOnline: Boolean get() = id < 0

    @OptIn(UnstableApi::class)
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .apply {
            // Controllers drop the playback URI; the request metadata is what reaches the service.
            if (isOnline) setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        }
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .apply { if (isOnline && durationMs > 0) setDurationMs(durationMs) }
                .build(),
        )
        .build()
}

internal fun OnlineTrack.toSong(): Song? {
    val url = previewUrl?.takeIf(ExtensionRegistryParser::isHttpsUrl) ?: return null
    val songId = onlineSongId(id)
    return Song(
        id = songId,
        uri = Uri.parse(url),
        title = title,
        artist = artist,
        album = album,
        albumId = songId,
        durationMs = durationMs,
        artworkUri = artworkUrl?.let(Uri::parse),
    )
}

/** Rebuilds an online song from the player queue, which outlives the search results and the activity. */
@OptIn(UnstableApi::class)
internal fun MediaItem.toOnlineSong(): Song? {
    val songId = mediaId.toLongOrNull()?.takeIf { it < 0 } ?: return null
    val source = requestMetadata.mediaUri?.takeIf { it.scheme == "https" } ?: return null
    return Song(
        id = songId,
        uri = source,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        albumId = songId,
        durationMs = mediaMetadata.durationMs ?: 0,
        artworkUri = mediaMetadata.artworkUri,
    )
}
