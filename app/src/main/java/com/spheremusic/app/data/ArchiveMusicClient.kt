package com.spheremusic.app.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Full tracks from Internet Archive items that declare an open license or belong to the live music archive. */
object ArchiveMusicClient {
    suspend fun search(query: String): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val terms = searchTerms(query)
        if (terms.isEmpty()) return@withContext emptyList()
        val phrase = terms.joinToString(" ")
        val albums = findItems("title:($phrase) OR creator:($phrase) OR subject:($phrase)")
            .ifEmpty { findItems(phrase) }
        val tracks = coroutineScope {
            albums.map { id -> async { itemTracks(id) } }.awaitAll().flatten()
        }
        rank(tracks, terms).take(MAX_TRACKS)
    }

    private suspend fun findItems(match: String): List<String> {
        val filter = "($match) AND mediatype:audio AND (licenseurl:* OR collection:etree) " +
            "AND NOT access-restricted-item:true AND NOT collection:(librivoxaudio OR podcasts OR samples_only)"
        val url = "https://archive.org/advancedsearch.php?q=${encode(filter)}" +
            "&fl%5B%5D=identifier&sort%5B%5D=downloads+desc&rows=$MAX_ITEMS&output=json"
        return parseIdentifiers(get(url))
    }

    // One slow or unavailable album must not hold back the others.
    private suspend fun itemTracks(identifier: String): List<OnlineTrack> = try {
        withTimeoutOrNull(ITEM_TIMEOUT_MS) { get("https://archive.org/metadata/${encode(identifier)}") }
            ?.let { parseTracks(identifier, it) }.orEmpty()
    } catch (_: IOException) {
        emptyList()
    } catch (_: JSONException) {
        emptyList()
    }

    internal fun searchTerms(query: String): List<String> =
        query.replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().lowercase().split(' ').filter(String::isNotEmpty)

    internal fun parseIdentifiers(json: String): List<String> {
        val documents = JSONObject(json).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        return (0 until documents.length()).mapNotNull {
            documents.optJSONObject(it)?.optString("identifier")?.takeIf(String::isNotBlank)
        }
    }

    internal fun parseTracks(identifier: String, json: String): List<OnlineTrack> {
        val root = JSONObject(json)
        val metadata = root.optJSONObject("metadata") ?: return emptyList()
        val files = root.optJSONArray("files") ?: return emptyList()
        if (metadata.text("access-restricted-item") == "true") return emptyList()
        val album = metadata.text("title").ifBlank { identifier }
        val creator = metadata.text("creator")
        val streamOnly = "stream_only" in metadata.values("collection")
        return (0 until files.length()).mapNotNull(files::optJSONObject)
            .filter { it.text("format") in FORMATS && it.text("private") != "true" }
            // Derivatives point at the file they were converted from, so each group is one song.
            .groupBy { file -> file.text("original").ifBlank { file.text("name") } }
            .values
            .mapNotNull { versions ->
                val file = versions.minBy(::preference)
                val name = file.text("name").takeIf(String::isNotBlank) ?: return@mapNotNull null
                fun tag(key: String) = versions.firstNotNullOfOrNull { it.text(key).takeIf(String::isNotBlank) }
                preference(file) to OnlineTrack(
                    id = "archive:$identifier/$name",
                    title = tag("title") ?: name.substringAfterLast('/').substringBeforeLast('.').replace('_', ' '),
                    artist = tag("artist") ?: creator.ifBlank { tag("creator") ?: PROVIDER },
                    album = tag("album") ?: album,
                    artworkUrl = "https://archive.org/services/img/${encode(identifier)}",
                    previewUrl = "https://archive.org/download/${encode(identifier)}/" +
                        name.split('/').joinToString("/", transform = ::encode),
                    provider = PROVIDER,
                    fullTrack = true,
                    canDownload = !streamOnly,
                    durationMs = parseDuration(file.text("length")),
                )
            }
            // Some albums upload every format as an original, which would list each song twice.
            .groupBy { (_, track) -> Triple(track.title, track.artist, (track.durationMs + 2_500) / 5_000) }
            .values
            .map { copies -> copies.minBy { it.first }.second }
            .take(MAX_TRACKS_PER_ITEM)
    }

    private fun preference(file: JSONObject): Int = FORMATS.indexOf(file.text("format"))

    internal fun rank(tracks: List<OnlineTrack>, terms: List<String>): List<OnlineTrack> =
        tracks.sortedByDescending { track ->
            val text = "${track.title} ${track.artist}".lowercase()
            terms.count(text::contains)
        }

    internal fun parseDuration(value: String): Long {
        val parts = value.split(':').map { it.toDoubleOrNull() ?: return 0 }
        return (parts.fold(0.0) { total, part -> total * 60 + part } * 1_000).toLong().coerceAtLeast(0)
    }

    private fun JSONObject.values(key: String): List<String> = when (val value = opt(key)) {
        is JSONArray -> (0 until value.length()).map(value::optString)
        null, JSONObject.NULL -> emptyList()
        else -> listOf(value.toString())
    }

    private fun JSONObject.text(key: String): String = values(key).joinToString(", ").trim()

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    private suspend fun get(url: String): String = suspendCancellableCoroutine { continuation ->
        val connection = URL(url).openConnection() as HttpURLConnection
        // Closing the socket is the only way to interrupt a blocked read when the search changes or times out.
        continuation.invokeOnCancellation { connection.disconnect() }
        continuation.resumeWith(runCatching { read(connection) })
    }

    private fun read(connection: HttpURLConnection): String {
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "SphereMusic/0.2.0 Android")
            if (connection.responseCode !in 200..299) {
                throw IOException("Internet Archive returned ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { it.readUpTo(MAX_RESPONSE_BYTES + 1) }
            if (bytes.size > MAX_RESPONSE_BYTES) throw IOException("Internet Archive response is too large")
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private const val PROVIDER = "Internet Archive"
    private const val ITEM_TIMEOUT_MS = 6_000L
    private const val MAX_ITEMS = 8
    private const val MAX_TRACKS_PER_ITEM = 40
    private const val MAX_TRACKS = 120
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024

    // Ordered by preference: small enough to stream on mobile data, then larger or lower quality versions.
    private val FORMATS = listOf(
        "VBR MP3", "320Kbps MP3", "256Kbps MP3", "192Kbps MP3", "160Kbps MP3", "128Kbps MP3", "MP3",
        "Ogg Vorbis", "Flac", "24bit Flac", "64Kbps MP3",
    )
}
