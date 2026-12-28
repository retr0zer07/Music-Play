package com.spheremusic.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Saves online tracks as regular audio files, so the library treats them like any other local song. */
class TrackDownloader(private val context: Context) {
    private val preferences = context.getSharedPreferences("sphere_downloads", Context.MODE_PRIVATE)

    suspend fun existing(ids: Collection<String>): Set<String> = withContext(Dispatchers.IO) {
        ids.filterTo(mutableSetOf()) { id -> preferences.getString(id, null)?.let { exists(Uri.parse(it)) } == true }
    }

    suspend fun download(track: OnlineTrack, onProgress: (Long, Long) -> Unit): Uri = withContext(Dispatchers.IO) {
        val url = track.previewUrl.orEmpty()
        if (!track.canDownload || !ExtensionRegistryParser.isHttpsUrl(url)) {
            throw PermanentDownloadException("This source does not allow downloads")
        }
        val directory = File(context.cacheDir, "downloads")
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create download directory")
        val temporary = File(directory, "current.part")
        try {
            val format = ResumableDownload(url, temporary).run(onProgress)
            val tag = if (format == AudioFormat.MP3 && !Id3Tag.isPresent(temporary)) {
                Id3Tag.build(track.title, track.artist, track.album, cover(track.artworkUrl))
            } else null
            val write: (OutputStream) -> Unit = { output ->
                tag?.let(output::write)
                temporary.inputStream().use { it.copyTo(output) }
            }
            val name = audioFileName(track.artist, track.title)
            val uri = if (Build.VERSION.SDK_INT >= 29) publish(track, name, format, write)
                else publishLegacy(name, format, write)
            preferences.edit().putString(track.id, uri.toString()).apply()
            uri
        } finally {
            temporary.delete()
        }
    }

    @RequiresApi(29)
    private fun publish(track: OnlineTrack, name: String, format: AudioFormat, write: (OutputStream) -> Unit): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "$name.${format.extension}")
            put(MediaStore.Audio.Media.MIME_TYPE, format.mimeType)
            put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/$FOLDER")
            put(MediaStore.Audio.Media.TITLE, track.title)
            put(MediaStore.Audio.Media.ARTIST, track.artist)
            put(MediaStore.Audio.Media.ALBUM, track.album)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values,
        ) ?: throw IOException("Cannot create audio file")
        var published = false
        try {
            resolver.openOutputStream(uri, "w")?.use(write) ?: throw IOException("Cannot write audio file")
            val ready = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            if (resolver.update(uri, ready, null, null) != 1) throw IOException("Cannot publish audio file")
            published = true
        } finally {
            if (!published) resolver.delete(uri, null, null)
        }
        return uri
    }

    @Suppress("DEPRECATION")
    private suspend fun publishLegacy(name: String, format: AudioFormat, write: (OutputStream) -> Unit): Uri {
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), FOLDER)
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create music directory")
        val file = generateSequence(0) { it + 1 }
            .map { File(directory, if (it == 0) "$name.${format.extension}" else "$name ($it).${format.extension}") }
            .first { !it.exists() }
        var published = false
        try {
            file.outputStream().use(write)
            val uri = suspendCancellableCoroutine<Uri?> { continuation ->
                MediaScannerConnection.scanFile(
                    context, arrayOf(file.path), arrayOf(format.mimeType),
                ) { _, scanned -> continuation.resume(scanned) }
            } ?: throw IOException("Android did not index the audio file")
            published = true
            return uri
        } finally {
            if (!published) file.delete()
        }
    }

    private fun cover(url: String?): ByteArray? {
        if (url == null || !ExtensionRegistryParser.isHttpsUrl(url)) return null
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.setRequestProperty("User-Agent", "SphereMusic/0.2.0 Android")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) null
                else connection.inputStream.use { it.readUpTo(MAX_COVER_BYTES + 1) }.takeIf { it.size <= MAX_COVER_BYTES }
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            null
        }
    }

    private fun exists(uri: Uri): Boolean = try {
        context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media._ID), null, null, null)
            ?.use { it.moveToFirst() } == true
    } catch (_: SecurityException) {
        false
    }

    private companion object {
        const val FOLDER = "Sphere Music"
        const val MAX_COVER_BYTES = 2 * 1024 * 1024
    }
}
