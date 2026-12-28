package com.spheremusic.app.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

internal enum class AudioFormat(val extension: String, val mimeType: String, private vararg val aliases: String) {
    MP3("mp3", "audio/mpeg", "audio/mp3", "audio/mpeg3", "audio/x-mpeg"),
    FLAC("flac", "audio/flac", "audio/x-flac"),
    OGG("ogg", "audio/ogg", "application/ogg", "audio/vorbis"),
    OPUS("opus", "audio/opus"),
    M4A("m4a", "audio/mp4", "audio/x-m4a", "audio/m4a"),
    AAC("aac", "audio/aac", "audio/x-aac"),
    WAV("wav", "audio/wav", "audio/x-wav", "audio/wave");

    companion object {
        /** Returns null for web pages, playlists and anything else that is not a plain audio file. */
        fun resolve(contentType: String?, path: String): AudioFormat? {
            val type = contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
            entries.firstOrNull { type == it.mimeType || type in it.aliases }?.let { return it }
            if (type.isNotEmpty() && type !in GENERIC_TYPES) return null
            val extension = path.substringAfterLast('/').substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == extension }
        }

        private val GENERIC_TYPES = setOf("application/octet-stream", "binary/octet-stream")
    }
}

internal class PermanentDownloadException(message: String) : IOException(message)

/** Downloads one file, resuming after network cuts and rejecting incomplete results. */
internal class ResumableDownload(
    private val url: String,
    private val target: File,
    private val retryDelayMs: Long = 1_000,
) {
    private var validator: String? = null

    suspend fun run(onProgress: (received: Long, total: Long) -> Unit): AudioFormat {
        target.delete()
        var failures = 0
        while (true) {
            try {
                return attempt(onProgress)
            } catch (error: PermanentDownloadException) {
                throw error
            } catch (error: IOException) {
                if (++failures > MAX_RETRIES) throw error
            }
            delay(retryDelayMs shl (failures - 1))
        }
    }

    private suspend fun attempt(onProgress: (Long, Long) -> Unit): AudioFormat {
        val previous = validator
        val offset = if (previous != null) target.length() else 0
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Accept-Encoding", "identity")
            connection.setRequestProperty("User-Agent", "SphereMusic/0.2.0 Android")
            if (previous != null && offset > 0) {
                connection.setRequestProperty("Range", "bytes=$offset-")
                // The server restarts from zero if the file changed, instead of mixing two versions.
                connection.setRequestProperty("If-Range", previous)
            }
            val code = connection.responseCode
            val resumed = code == HttpURLConnection.HTTP_PARTIAL && offset > 0
            when {
                resumed -> {
                    if (connection.getHeaderField("Content-Range")?.startsWith("bytes $offset-") != true) {
                        validator = null
                        throw IOException("Server resumed at an unexpected position")
                    }
                }
                code == HttpURLConnection.HTTP_OK -> Unit
                code == HTTP_RANGE_NOT_SATISFIABLE -> {
                    validator = null
                    throw IOException("Server rejected the resume position")
                }
                code == HttpURLConnection.HTTP_CLIENT_TIMEOUT || code == HTTP_TOO_MANY_REQUESTS || code >= 500 ->
                    throw IOException("Download returned $code")
                else -> throw PermanentDownloadException("Download returned $code")
            }
            val format = AudioFormat.resolve(connection.contentType, connection.url.path)
                ?: throw PermanentDownloadException("Unsupported audio type ${connection.contentType}")
            validator = connection.getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }
                ?: connection.getHeaderField("Last-Modified")

            val start = if (resumed) offset else 0
            val length = connection.getHeaderField("Content-Length")?.toLongOrNull() ?: -1
            val total = if (length >= 0) start + length else -1
            if (total > MAX_BYTES) throw PermanentDownloadException("Audio file is too large")
            var received = start
            connection.inputStream.use { input ->
                FileOutputStream(target, resumed).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count == -1) break
                        output.write(buffer, 0, count)
                        received += count
                        if (received > MAX_BYTES) throw PermanentDownloadException("Audio file is too large")
                        onProgress(received, total)
                    }
                }
            }
            if (received == 0L) throw IOException("Downloaded audio is empty")
            if (total >= 0 && received != total) throw IOException("Download truncated ($received/$total bytes)")
            return format
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_RETRIES = 5
        const val MAX_BYTES = 1024L * 1024 * 1024
        const val HTTP_RANGE_NOT_SATISFIABLE = 416
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}

/** Minimal ID3v2.3 header so untagged MP3 downloads keep their title, artist, album and cover. */
internal object Id3Tag {
    fun isPresent(file: File): Boolean =
        file.inputStream().use { it.readUpTo(3) }.contentEquals("ID3".toByteArray(Charsets.ISO_8859_1))

    fun build(title: String, artist: String, album: String, cover: ByteArray?): ByteArray {
        val frames = ByteArrayOutputStream()
        listOf("TIT2" to title, "TPE1" to artist, "TALB" to album).forEach { (id, value) ->
            if (value.isNotBlank()) frames.write(frame(id, byteArrayOf(1) + utf16(value)))
        }
        val coverType = cover?.let(::imageType)
        if (cover != null && coverType != null) {
            val header = byteArrayOf(0) + coverType.toByteArray(Charsets.ISO_8859_1) + byteArrayOf(0, FRONT_COVER, 0)
            frames.write(frame("APIC", header + cover))
        }
        val size = frames.size()
        val header = "ID3".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(
            3, 0, 0,
            (size shr 21 and 0x7f).toByte(), (size shr 14 and 0x7f).toByte(),
            (size shr 7 and 0x7f).toByte(), (size and 0x7f).toByte(),
        )
        return header + frames.toByteArray()
    }

    private fun frame(id: String, body: ByteArray): ByteArray = id.toByteArray(Charsets.ISO_8859_1) + byteArrayOf(
        (body.size shr 24).toByte(), (body.size shr 16).toByte(), (body.size shr 8).toByte(), body.size.toByte(), 0, 0,
    ) + body

    private fun utf16(value: String): ByteArray =
        byteArrayOf(0xff.toByte(), 0xfe.toByte()) + value.toByteArray(Charsets.UTF_16LE)

    private fun imageType(bytes: ByteArray): String? = when {
        bytes.size > 3 && bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() -> "image/jpeg"
        bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
        else -> null
    }

    private const val FRONT_COVER: Byte = 3
}

internal fun audioFileName(artist: String, title: String): String =
    listOf(artist, title).filter(String::isNotBlank).joinToString(" - ")
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+"), " ")
        .replace(Regex("\\s+"), " ")
        .take(120)
        .trim(' ', '.')
        .ifBlank { "Audio" }
