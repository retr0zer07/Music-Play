package com.spheremusic.app.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class LrclibClient(private val context: Context) {
    suspend fun lyrics(song: Song): Lyrics? = withContext(Dispatchers.IO) {
        readCache(song)?.let { return@withContext it }
        if (song.title.isBlank() || song.artist.isBlank()) return@withContext null

        val uri = Uri.Builder()
            .scheme("https")
            .authority("lrclib.net")
            .path("api/get")
            .appendQueryParameter("track_name", song.title)
            .appendQueryParameter("artist_name", song.artist)
            .appendQueryParameter("album_name", song.album)
            .appendQueryParameter("duration", (song.durationMs / 1000).toString())
            .build()
        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SphereMusic/0.1.8 (Android local music player)")
        }
        try {
            when (connection.responseCode) {
                HttpURLConnection.HTTP_NOT_FOUND -> return@withContext null
                in 200..299 -> Unit
                else -> throw IOException("LRCLIB returned ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { it.readUpTo(MAX_RESPONSE_LENGTH + 1) }
            check(bytes.size <= MAX_RESPONSE_LENGTH) { "LRCLIB response is too large" }
            val body = bytes.toString(Charsets.UTF_8)
            val text = extractJsonString(body, "syncedLyrics")
                ?: extractJsonString(body, "plainLyrics")
                ?: return@withContext null
            LyricsParser.parse(text)?.also { writeCache(song, text) }
        } finally {
            connection.disconnect()
        }
    }

    private fun readCache(song: Song): Lyrics? {
        val file = cacheFile(song)
        if (!file.isFile || file.length() > MAX_RESPONSE_LENGTH) return null
        return LyricsParser.parse(file.readText())
    }

    private fun writeCache(song: Song, text: String) {
        val directory = File(context.cacheDir, CACHE_DIRECTORY)
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create LRCLIB cache")
        val temporary = File(directory, "${cacheKey(song)}.tmp")
        val target = File(directory, "${cacheKey(song)}.lrc")
        temporary.writeText(text, Charsets.UTF_8)
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    private fun cacheFile(song: Song): File =
        File(context.cacheDir, "$CACHE_DIRECTORY/${cacheKey(song)}.lrc")

    private fun cacheKey(song: Song): String =
        "${song.id}-${song.title}-${song.artist}-${song.durationMs}".hashCode().toString()
}

internal fun extractJsonString(json: String, key: String): String? {
    val quotedKey = Regex("\"${Regex.escape(key)}\"\\s*:\\s*")
    val match = quotedKey.find(json) ?: return null
    var index = match.range.last + 1
    if (index >= json.length) return null
    if (json.startsWith("null", index)) return null
    if (json[index] != '"') return null
    index++
    val output = StringBuilder()
    while (index < json.length) {
        when (val character = json[index++]) {
            '"' -> return output.toString()
            '\\' -> {
                if (index >= json.length) return null
                when (val escaped = json[index++]) {
                    '"' -> output.append('"')
                    '\\' -> output.append('\\')
                    '/' -> output.append('/')
                    'b' -> output.append('\b')
                    'f' -> output.append('\u000c')
                    'n' -> output.append('\n')
                    'r' -> output.append('\r')
                    't' -> output.append('\t')
                    'u' -> {
                        if (index + 4 > json.length) return null
                        val code = json.substring(index, index + 4).toIntOrNull(16) ?: return null
                        output.append(code.toChar())
                        index += 4
                    }
                    else -> {
                        output.append('\\').append(escaped)
                    }
                }
            }
            else -> output.append(character)
        }
    }
    return null
}

private const val CACHE_DIRECTORY = "lrclib"
private const val MAX_RESPONSE_LENGTH = 1_048_576
