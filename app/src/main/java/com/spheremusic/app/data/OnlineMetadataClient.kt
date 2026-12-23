package com.spheremusic.app.data

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class OnlineMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: Uri?,
)

object OnlineMetadataClient {
    private val requestLock = Mutex()
    private var lastRequestAt = 0L

    suspend fun lookup(context: Context, song: Song): OnlineMetadata? = withContext(Dispatchers.IO) {
        if (!isSearchable(song.title, song.artist)) return@withContext null
        val preferences = context.getSharedPreferences(CACHE_PREFERENCES, Context.MODE_PRIVATE)
        val key = cacheKey(song)
        preferences.getString(key, null)?.let(::decode)?.let { return@withContext it }
        preferences.getBoolean("$key:miss", false).let { if (it) return@withContext null }

        val result = requestLock.withLock {
            val wait = MIN_REQUEST_INTERVAL_MS - (System.currentTimeMillis() - lastRequestAt)
            if (wait > 0) delay(wait)
            lastRequestAt = System.currentTimeMillis()
            request(song)
        }
        val entries = preferences.getString(CACHE_QUEUE, "").orEmpty()
            .split(',')
            .filter(String::isNotBlank)
            .toMutableList()
        entries.remove(key)
        entries += key
        val editor = preferences.edit()
        if (result == null) editor.putBoolean("$key:miss", true)
        else editor.putString(key, encode(result))
        while (entries.size > MAX_CACHE_ENTRIES) {
            val removed = entries.removeAt(0)
            editor.remove(removed).remove("$removed:miss")
        }
        editor.putString(CACHE_QUEUE, entries.joinToString(",")).apply()
        result
    }

    private fun request(song: Song): OnlineMetadata? {
        val query = "recording:\"${musicBrainzEscape(song.title)}\" AND artist:\"${musicBrainzEscape(song.artist)}\""
        val uri = Uri.Builder()
            .scheme("https")
            .authority("musicbrainz.org")
            .path("ws/2/recording")
            .appendQueryParameter("query", query)
            .appendQueryParameter("limit", "1")
            .appendQueryParameter("fmt", "json")
            .build()
        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SphereMusic/0.1.8 (Android local music player)")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                throw IOException("MusicBrainz returned ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { it.readUpTo(MAX_RESPONSE_BYTES + 1) }
            check(bytes.size <= MAX_RESPONSE_BYTES) { "MusicBrainz response is too large" }
            parseMetadata(bytes.toString(Charsets.UTF_8))
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(metadata: OnlineMetadata): String =
        listOf(metadata.title, metadata.artist, metadata.album, metadata.artworkUri?.toString().orEmpty())
            .joinToString("\u001f")

    private fun decode(value: String): OnlineMetadata? {
        val fields = value.split('\u001f')
        if (fields.size != 4) return null
        return OnlineMetadata(
            fields[0],
            fields[1],
            fields[2],
            fields[3].takeIf(String::isNotBlank)?.let(Uri::parse),
        )
    }

    private fun cacheKey(song: Song): String =
        "${song.title.trim().lowercase()}\u001e${song.artist.trim().lowercase()}".hashCode().toString()
}

internal fun parseMusicBrainzMetadata(json: String): OnlineMetadata? {
    val firstRecording = firstObjectInArray(json, "recordings") ?: return null
    val release = firstObjectInArray(firstRecording, "releases")
    val releaseId = release?.let { extractJsonString(it, "id") }
    return OnlineMetadata(
        title = extractJsonString(firstRecording, "title") ?: return null,
        artist = firstArtist(firstRecording) ?: return null,
        album = release?.let { extractJsonString(it, "title") }.orEmpty(),
        artworkUri = releaseId?.let { Uri.parse("https://coverartarchive.org/release/$it/front-500") },
    )
}

internal fun firstArtist(recording: String): String? {
    val credit = firstObjectInArray(recording, "artist-credit") ?: return null
    val artist = firstObject(credit, "artist") ?: return null
    return extractJsonString(artist, "name")
}

private fun firstObjectInArray(json: String, key: String): String? {
    val keyPattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[")
    val start = keyPattern.find(json)?.range?.last?.plus(1) ?: return null
    var index = start
    while (index < json.length && json[index].isWhitespace()) index++
    if (index >= json.length || json[index] != '{') return null
    var depth = 0
    var string = false
    var escaped = false
    for (cursor in index until json.length) {
        val character = json[cursor]
        if (string) {
            if (escaped) escaped = false
            else if (character == '\\') escaped = true
            else if (character == '"') string = false
        } else {
            when (character) {
                '"' -> string = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return json.substring(index, cursor + 1)
                }

                private fun firstObject(json: String, key: String): String? {
                    val start = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\{").find(json)?.range?.last() ?: return null
                    var depth = 0
                    var string = false
                    var escaped = false
                    for (cursor in start until json.length) {
                        val character = json[cursor]
                        if (string) {
                            if (escaped) escaped = false
                            else if (character == '\\') escaped = true
                            else if (character == '"') string = false
                        } else {
                            when (character) {
                                '"' -> string = true
                                '{' -> depth++
                                '}' -> {
                                    depth--
                                    if (depth == 0) return json.substring(start, cursor + 1)
                                }
                            }
                        }
                    }
                    return null
                }
            }
        }
    }
    return null
}

private fun musicBrainzEscape(value: String): String =
    value.trim().replace("\\", "\\\\").replace("\"", "\\\"")

private fun isSearchable(title: String, artist: String): Boolean =
    title.isNotBlank() &&
        artist.isNotBlank() &&
        !title.equals("Sin título", true) &&
        !artist.equals("Artista desconocido", true)

private const val CACHE_PREFERENCES = "sphere_online_metadata"
private const val CACHE_QUEUE = "cache_queue"
private const val MIN_REQUEST_INTERVAL_MS = 1_100L
private const val MAX_RESPONSE_BYTES = 262_144
private const val MAX_CACHE_ENTRIES = 200

private fun parseMetadata(json: String): OnlineMetadata? = parseMusicBrainzMetadata(json)
