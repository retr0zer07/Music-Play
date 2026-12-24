package com.spheremusic.app.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.max

data class ProfileTrackStat(
    val songId: String,
    val title: String,
    val artist: String,
    val listenedMs: Long,
)

data class ProfileSnapshot(
    val name: String,
    val photoUri: String?,
    val listenedMs: Long,
    val tracks: List<ProfileTrackStat>,
) {
    val topTrack: ProfileTrackStat? = tracks.maxByOrNull(ProfileTrackStat::listenedMs)
    val topArtist: String? = tracks
        .filter { it.artist.isNotBlank() }
        .groupingBy(ProfileTrackStat::artist)
        .fold(0L) { total, track -> total + track.listenedMs }
        .maxByOrNull(Map.Entry<String, Long>::value)
        ?.key
    val rankedTracks: List<ProfileTrackStat> = tracks
        .sortedByDescending(ProfileTrackStat::listenedMs)
        .take(100)
}

class ProfileStore(private val context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun snapshot(): ProfileSnapshot {
        val tracks = preferences.all.asSequence()
            .filter { (key, value) -> key.startsWith(TRACK_TIME_PREFIX) && value is Long }
            .mapNotNull { (key, value) ->
                val songId = key.removePrefix(TRACK_TIME_PREFIX)
                ProfileTrackStat(
                    songId = songId,
                    title = preferences.getString("$TRACK_TITLE_PREFIX$songId", "").orEmpty(),
                    artist = preferences.getString("$TRACK_ARTIST_PREFIX$songId", "").orEmpty(),
                    listenedMs = (value as Long).coerceAtLeast(0),
                ).takeIf { it.listenedMs > 0 }
            }
            .toList()
        return ProfileSnapshot(
            name = preferences.getString(KEY_NAME, DEFAULT_NAME)?.trim()?.ifBlank { DEFAULT_NAME } ?: DEFAULT_NAME,
            photoUri = preferences.getString(KEY_PHOTO_URI, null),
            listenedMs = preferences.getLong(KEY_LISTENED_MS, 0).coerceAtLeast(0),
            tracks = tracks,
        )
    }

    fun saveName(name: String) {
        val cleanName = name.trim().take(MAX_NAME_LENGTH)
        require(cleanName.isNotEmpty()) { "Profile name cannot be blank" }
        preferences.edit().putString(KEY_NAME, cleanName).apply()
    }

    fun onboardingComplete(): Boolean = preferences.getBoolean(KEY_ONBOARDING_COMPLETE, false)

    fun completeOnboarding() {
        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETE, true).apply()
    }

    fun savePhoto(source: Uri) {
        val target = File(context.filesDir, PROFILE_PHOTO_FILE)
        val partial = File(context.filesDir, "$PROFILE_PHOTO_FILE.part")
        partial.delete()
        try {
            context.contentResolver.openInputStream(source)?.use { input ->
                partial.outputStream().use(input::copyTo)
            } ?: throw IOException("Selected photo cannot be read")
            if (target.exists() && !target.delete()) throw IOException("Cannot replace profile photo")
            if (!partial.renameTo(target)) throw IOException("Cannot save profile photo")
            preferences.edit().putString(KEY_PHOTO_URI, Uri.fromFile(target).toString()).apply()
        } finally {
            partial.delete()
        }
    }

    fun recordListening(songId: String, title: String, artist: String, listenedMs: Long) {
        if (listenedMs <= 0 || songId.isBlank()) return
        preferences.edit()
            .putLong(
                KEY_LISTENED_MS,
                max(0, preferences.getLong(KEY_LISTENED_MS, 0)) + listenedMs,
            )
            .putLong(
                "$TRACK_TIME_PREFIX$songId",
                max(0, preferences.getLong("$TRACK_TIME_PREFIX$songId", 0)) + listenedMs,
            )
            .putString("$TRACK_TITLE_PREFIX$songId", title)
            .putString("$TRACK_ARTIST_PREFIX$songId", artist)
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "sphere_profile"
        const val KEY_NAME = "name"
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        const val KEY_PHOTO_URI = "photo_uri"
        const val KEY_LISTENED_MS = "listened_ms"
        const val TRACK_TIME_PREFIX = "track_time_"
        const val TRACK_TITLE_PREFIX = "track_title_"
        const val TRACK_ARTIST_PREFIX = "track_artist_"
        const val DEFAULT_NAME = "Sphere"
        const val MAX_NAME_LENGTH = 30
        const val PROFILE_PHOTO_FILE = "profile-photo"
    }
}
