package com.spheremusic.app.data

import java.nio.ByteBuffer
import java.security.MessageDigest

data class OnlineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val previewUrl: String?,
    val provider: String = "iTunes",
    val fullTrack: Boolean = false,
    val canDownload: Boolean = false,
    val durationMs: Long = 0,
)

/** MediaStore ids are positive, so negative ids identify online songs without colliding with local ones. */
internal fun onlineSongId(trackId: String): Long =
    ByteBuffer.wrap(MessageDigest.getInstance("SHA-256").digest(trackId.toByteArray())).long or Long.MIN_VALUE

object OnlineTrackJson {
    fun parseSearch(json: String, limit: Int = 30): List<OnlineTrack> {
        val results = firstArray(json, "results") ?: return emptyList()
        return objects(results).take(limit).mapNotNull(::parseTrack)
    }

    private fun parseTrack(json: String): OnlineTrack? {
        val id = extractJsonString(json, "trackId")
            ?: extractJsonNumber(json, "trackId")
            ?: extractJsonString(json, "collectionId")
            ?: extractJsonNumber(json, "collectionId")
            ?: return null
        val preview = extractJsonString(json, "previewUrl")
        val title = extractJsonString(json, "trackName") ?: return null
        val artist = extractJsonString(json, "artistName") ?: return null
        if (preview.isNullOrBlank()) return null
        return OnlineTrack(
            id = id,
            title = title,
            artist = artist,
            album = extractJsonString(json, "collectionName").orEmpty(),
            artworkUrl = extractJsonString(json, "artworkUrl100")?.replace("100x100", "600x600"),
            previewUrl = preview,
            provider = "iTunes",
        )
    }

    private fun extractJsonNumber(json: String, key: String): String? =
        Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
            .find(json)
            ?.groupValues
            ?.getOrNull(1)

    private fun firstArray(json: String, key: String): String? {
        val start = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[").find(json)?.range?.last() ?: return null
        return objectRange(json, start, '[', ']')
    }

    private fun objects(array: String): List<String> {
        val result = mutableListOf<String>()
        var index = 0
        while (index < array.length) {
            if (array[index] == '{') {
                objectRange(array, index, '{', '}')?.let {
                    result += it
                    index += it.length
                } ?: break
            } else index++
        }
        return result
    }

    private fun objectRange(text: String, start: Int, open: Char, close: Char): String? {
        var depth = 0
        var string = false
        var escaped = false
        for (index in start until text.length) {
            val char = text[index]
            if (string) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == '"') string = false
            } else {
                when (char) {
                    '"' -> string = true
                    open -> depth++
                    close -> {
                        depth--
                        if (depth == 0) return text.substring(start, index + 1)
                    }
                }
            }
        }
        return null
    }
}
