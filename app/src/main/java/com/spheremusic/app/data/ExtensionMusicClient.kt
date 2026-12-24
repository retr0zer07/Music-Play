package com.spheremusic.app.data

import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object ExtensionMusicClient {
    suspend fun search(extension: MusicExtension, query: String): List<OnlineTrack> =
        withContext(Dispatchers.IO) {
            val searchUrl = extension.searchUrl ?: return@withContext emptyList()
            val uri = Uri.parse(searchUrl).buildUpon()
                .appendQueryParameter("q", query.trim())
                .build()
            val connection = URL(uri.toString()).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "SphereMusic/0.2.0 Android")
                if (connection.responseCode !in 200..299) {
                    throw IOException("${extension.name} returned ${connection.responseCode}")
                }
                val bytes = connection.inputStream.use { it.readUpTo(MAX_RESPONSE_BYTES + 1) }
                if (bytes.size > MAX_RESPONSE_BYTES) throw IOException("Search response is too large")
                parseResults(extension, bytes.toString(Charsets.UTF_8))
            } finally {
                connection.disconnect()
            }
        }

    internal fun parseResults(extension: MusicExtension, json: String): List<OnlineTrack> {
        val root = JSONObject(json)
        val results = root.optJSONArray("results") ?: root.optJSONArray("data") ?: return emptyList()
        return (0 until minOf(results.length(), 30)).mapNotNull { index ->
            val item = results.getJSONObject(index)
            val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val title = item.optString("title").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val artist = item.optString("artist").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val playbackUrl = item.optString("streamUrl").takeIf(String::isNotBlank)
                ?: extension.streamUrl?.replace("{id}", Uri.encode(id))
            if (!ExtensionRegistryParser.isHttpsUrl(playbackUrl.orEmpty())) return@mapNotNull null
            OnlineTrack(
                id = "${extension.id}:$id",
                title = title,
                artist = artist,
                album = item.optString("album"),
                artworkUrl = item.optString("artworkUrl").takeIf(ExtensionRegistryParser::isHttpsUrl),
                previewUrl = playbackUrl,
                provider = extension.name,
                fullTrack = true,
            )
        }
    }

    private const val MAX_RESPONSE_BYTES = 1024 * 1024
}

private fun java.io.InputStream.readUpTo(limit: Int): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count == -1) break
        output.write(buffer, 0, count)
        if (output.size() > limit) break
    }
    return output.toByteArray()
}
