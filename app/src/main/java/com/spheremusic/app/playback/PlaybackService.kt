package com.spheremusic.app.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.spheremusic.app.MainActivity
import com.spheremusic.app.R
import com.spheremusic.app.data.MusicRepository
import com.spheremusic.app.data.PlaylistStore
import com.spheremusic.app.data.ProfileStore
import com.spheremusic.app.data.Song
import com.spheremusic.app.data.toOnlineSong
import com.spheremusic.app.ui.KEY_CROSSFADE_SECONDS
import com.spheremusic.app.ui.KEY_GAPLESS_PLAYBACK
import com.spheremusic.app.ui.KEY_PLAY_WITH_OTHER_APPS
import com.spheremusic.app.ui.PLAYBACK_PREFERENCES_NAME
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaLibraryService() {
    private var session: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository by lazy { MusicRepository(this) }
    private val profileStore by lazy { ProfileStore(this) }
    private val playlistStore by lazy {
        PlaylistStore(getSharedPreferences("sphere_playlists", Context.MODE_PRIVATE))
    }
    private var listeningItemId: String? = null
    private var listeningTitle = ""
    private var listeningArtist = ""
    private var pendingListeningMs = 0L
    private var lastPlaybackPersistAt = 0L
    private var crossfadeMs = 0L
    private var transitionStartedAt = 0L
    private var skippedStreams = 0
    private var exoPlayer: ExoPlayer? = null
    private lateinit var playbackPreferences: SharedPreferences
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key == KEY_CROSSFADE_SECONDS || key == KEY_GAPLESS_PLAYBACK || key == KEY_PLAY_WITH_OTHER_APPS) {
            applyPlaybackSettings()
        }
    }

    override fun onCreate() {
        super.onCreate()
        EqualizerControl.initialize(this)
        playbackPreferences = getSharedPreferences(PLAYBACK_PREFERENCES_NAME, Context.MODE_PRIVATE)
        playbackPreferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        val player = ExoPlayer.Builder(this)
            .withStreaming(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        exoPlayer = player
        applyPlaybackSettings(player)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerControl.attach(audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                flushListening()
                listeningItemId = mediaItem?.mediaId
                listeningTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                listeningArtist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty()
                transitionStartedAt = SystemClock.elapsedRealtime()
                player.volume = if (crossfadeMs > 0 && player.isPlaying) 0f else 1f
                persistPlayback(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) flushListening()
                persistPlayback(player)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) skippedStreams = 0
            }

            override fun onPlayerError(error: PlaybackException) {
                // A removed online file should not stop the queue; lost connections keep the position to retry.
                val unavailable = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
                val online = player.currentMediaItem?.toOnlineSong() != null
                if (online && unavailable && player.hasNextMediaItem() && skippedStreams < MAX_SKIPPED_STREAMS) {
                    skippedStreams++
                    player.seekToNextMediaItem()
                    player.prepare()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                persistPlayback(player)
            }
        })
        EqualizerControl.attach(player.audioSessionId)
        val activity = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) {
                if (shuffleModeEnabled && !player.shuffleModeEnabled) {
                    player.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(
                        shuffleSequence(player.mediaItemCount, player.currentMediaItemIndex),
                        kotlin.random.Random.nextLong(),
                    ))
                    if (player.repeatMode == Player.REPEAT_MODE_ONE) player.repeatMode = Player.REPEAT_MODE_OFF
                }
                player.shuffleModeEnabled = shuffleModeEnabled
            }
        }
        session = MediaLibrarySession.Builder(this, sessionPlayer, LibraryCallback())
            .setSessionActivity(activity)
            .build()
        serviceScope.launch {
            var previousTick = SystemClock.elapsedRealtime()
            while (true) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - previousTick).coerceIn(0, 5_000)
                previousTick = now
                if (player.isPlaying) {
                    if (listeningItemId == null) {
                        listeningItemId = player.currentMediaItem?.mediaId
                        listeningTitle = player.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty()
                        listeningArtist = player.currentMediaItem?.mediaMetadata?.artist?.toString().orEmpty()
                    }
                    pendingListeningMs += elapsed
                    if (pendingListeningMs >= 5_000) flushListening()
                    if (now - lastPlaybackPersistAt >= 5_000) persistPlayback(player)
                    applyCrossfadeVolume(player, now)
                }
            }
        }
    }

    private fun flushListening() {
        val songId = listeningItemId
        if (songId != null && pendingListeningMs > 0) {
            profileStore.recordListening(songId, listeningTitle, listeningArtist, pendingListeningMs)
        }
        pendingListeningMs = 0
    }

    private fun persistPlayback(player: Player) {
        // Only library songs can be restored after the process ends.
        val songId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it >= 0 } ?: return
        repository.savePlaybackSnapshot(songId, player.currentPosition.coerceAtLeast(0))
        lastPlaybackPersistAt = SystemClock.elapsedRealtime()
    }

    private fun applyPlaybackSettings(player: ExoPlayer? = null) {
        val activePlayer = player ?: exoPlayer ?: return
        val playWithOtherApps = playbackPreferences.getBoolean(KEY_PLAY_WITH_OTHER_APPS, false)
        activePlayer.setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            !playWithOtherApps,
        )
        activePlayer.skipSilenceEnabled = playbackPreferences.getBoolean(KEY_GAPLESS_PLAYBACK, true)
        crossfadeMs = (playbackPreferences.getFloat(KEY_CROSSFADE_SECONDS, 0f) * 1_000).toLong()
        if (crossfadeMs == 0L) activePlayer.volume = 1f
    }

    private fun applyCrossfadeVolume(player: ExoPlayer, now: Long) {
        if (crossfadeMs == 0L) {
            if (player.volume != 1f) player.volume = 1f
            return
        }
        val elapsedSinceTransition = (now - transitionStartedAt).coerceAtLeast(0)
        val fadeIn = if (transitionStartedAt > 0 && elapsedSinceTransition < crossfadeMs) {
            (elapsedSinceTransition.toFloat() / crossfadeMs).coerceIn(0f, 1f)
        } else 1f
        val remaining = (player.duration.takeIf { it > 0 } ?: C.TIME_UNSET) - player.currentPosition
        val fadeOut = if (remaining in 0 until crossfadeMs) {
            (remaining.toFloat() / crossfadeMs).coerceIn(0f, 1f)
        } else 1f
        player.volume = minOf(fadeIn, fadeOut)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    private inner class LibraryCallback : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult =
            if (controller.isTrusted || controller.packageName == packageName) {
                MediaSession.ConnectionResult.accept(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS,
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS,
                )
            } else {
                MediaSession.ConnectionResult.reject()
            }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            immediate(LibraryResult.ofItem(browsable(ROOT, getString(R.string.app_name)), params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<com.google.common.collect.ImmutableList<MediaItem>>> =
            resultFuture {
                val items = children(parentId)
                val start = page.coerceAtLeast(0) * pageSize.coerceAtLeast(0)
                LibraryResult.ofItemList(items.drop(start).take(if (pageSize > 0) pageSize else items.size), params)
            }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            resultFuture {
                val item = if (mediaId == ROOT) browsable(ROOT, getString(R.string.app_name))
                    else findSong(mediaId)?.let(::playable)
                if (item == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                else LibraryResult.ofItem(item, null)
            }

        override fun onAddMediaItems(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> =
            resultFuture {
                // Only this app may queue network audio; other controllers are limited to the library.
                val online = if (controller.packageName == packageName) {
                    mediaItems.mapNotNull(MediaItem::toOnlineSong).associateBy { it.id.toString() }
                } else emptyMap()
                val songs = if (mediaItems.all { it.mediaId in online }) emptyMap()
                    else repository.songs().associateBy { it.id.toString() }
                mediaItems.mapNotNull { item ->
                    online[item.mediaId]?.toMediaItem() ?: songs[item.mediaId]?.let(::playable)
                }
            }

        private suspend fun children(parentId: String): List<MediaItem> {
            val songs = repository.songs()
            return when {
                parentId == ROOT -> listOf(
                    browsable(SONGS, getString(R.string.library)),
                    browsable(ALBUMS, getString(R.string.albums)),
                    browsable(FAVORITES, getString(R.string.favorites)),
                    browsable(PLAYLISTS, getString(R.string.playlists)),
                )
                parentId == SONGS -> songs.sortedBy { it.title.lowercase() }.map(::playable)
                parentId == ALBUMS -> songs.groupBy { it.albumId }.values.map { album ->
                    browsable("$ALBUM_PREFIX${album.first().albumId}", album.first().album, album.first())
                }
                parentId == FAVORITES -> {
                    val favorites = repository.favorites()
                    songs.filter { it.id in favorites }.map(::playable)
                }
                parentId == PLAYLISTS -> playlistStore.load().map {
                    browsable("$PLAYLIST_PREFIX${it.id}", it.name)
                }
                parentId.startsWith(ALBUM_PREFIX) -> {
                    val id = parentId.removePrefix(ALBUM_PREFIX).toLongOrNull()
                    songs.filter { it.albumId == id }.map(::playable)
                }
                parentId.startsWith(PLAYLIST_PREFIX) -> {
                    val id = parentId.removePrefix(PLAYLIST_PREFIX)
                    val songIds = playlistStore.load().firstOrNull { it.id == id }?.songIds.orEmpty()
                    songs.associateBy { it.id }.let { byId -> songIds.mapNotNull(byId::get).map(::playable) }
                }
                else -> emptyList()
            }
        }

        private suspend fun findSong(mediaId: String): Song? {
            val songId = mediaId.removePrefix(SONG_PREFIX).toLongOrNull() ?: return null
            return repository.songs().firstOrNull { it.id == songId }
        }
    }

    private fun browsable(id: String, title: String, song: Song? = null) =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(song?.artist)
                    .setArtworkUri(song?.artworkUri)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build(),
            )
            .build()

    private fun playable(song: Song) =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.artworkUri)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build(),
            )
            .build()

    private fun <T> resultFuture(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        serviceScope.launch {
            try {
                future.set(block())
            } catch (error: SecurityException) {
                future.setException(error)
            } catch (error: IOException) {
                future.setException(error)
            }
        }
        return future
    }

    private fun <T> immediate(value: T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        future.set(value)
        return future
    }

    override fun onDestroy() {
        session?.player?.let(::persistPlayback)
        flushListening()
        EqualizerControl.release()
        playbackPreferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        session?.run {
            player.release()
            release()
        }
        session = null
        exoPlayer = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val ROOT = "root"
        const val SONGS = "songs"
        const val ALBUMS = "albums"
        const val FAVORITES = "favorites"
        const val PLAYLISTS = "playlists"
        const val SONG_PREFIX = "song:"
        const val ALBUM_PREFIX = "album:"
        const val PLAYLIST_PREFIX = "playlist:"
        const val MAX_SKIPPED_STREAMS = 3
    }
}
