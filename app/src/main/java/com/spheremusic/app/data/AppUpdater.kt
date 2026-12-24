package com.spheremusic.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppRelease(
    val version: String,
    val notes: String,
    val apkUrl: String,
)

sealed interface UpdateDownloadResult {
    data class Ready(val apk: File) : UpdateDownloadResult
    data class PermissionRequired(val settingsIntent: Intent) : UpdateDownloadResult
}

class AppUpdater(private val context: Context) {
    suspend fun latestRelease(currentVersion: String): AppRelease? = withContext(Dispatchers.IO) {
        val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "SphereMusic-Android")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub returned ${connection.responseCode}")
            }
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val release = json.getJSONArray("assets").let { assets ->
                (0 until assets.length()).asSequence()
                    .map(assets::getJSONObject)
                    .firstOrNull {
                        it.getString("name").endsWith(".apk", ignoreCase = true) &&
                            isAllowedDownloadUrl(it.getString("browser_download_url"))
                    }
            } ?: throw IOException("Release does not contain an APK")
            val version = json.getString("tag_name").removePrefix("v")
            if (!isNewerVersion(version, currentVersion)) null else {
                AppRelease(
                    version = version,
                    notes = json.optString("body"),
                    apkUrl = release.getString("browser_download_url"),
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(release: AppRelease): File = withContext(Dispatchers.IO) {
        if (!isAllowedDownloadUrl(release.apkUrl)) throw IOException("Invalid update URL")
        val directory = File(context.cacheDir, UPDATE_DIRECTORY)
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Cannot create update directory")
        val target = File(directory, UPDATE_FILE)
        val partial = File(directory, "$UPDATE_FILE.part")
        partial.delete()
        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 60_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "SphereMusic-Android")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Download returned ${connection.responseCode}")
            }
            val contentLength = connection.contentLengthLong
            if (contentLength > MAX_APK_SIZE) throw IOException("APK is too large")
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    var total = 0L
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count == -1) break
                        total += count
                        if (total > MAX_APK_SIZE) throw IOException("APK is too large")
                        output.write(buffer, 0, count)
                    }
                    if (total == 0L) throw IOException("Downloaded APK is empty")
                }
            }
            if (target.exists() && !target.delete()) throw IOException("Cannot replace previous APK")
            if (!partial.renameTo(target)) throw IOException("Cannot finish APK download")
            target
        } finally {
            connection.disconnect()
            partial.delete()
        }
    }

    fun install(apk: File): UpdateDownloadResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return UpdateDownloadResult.PermissionRequired(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.update-provider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return UpdateDownloadResult.Ready(apk)
    }

    private fun isAllowedDownloadUrl(value: String): Boolean = runCatching {
        URL(value).let {
            it.protocol == "https" && it.host.equals("github.com", ignoreCase = true)
        }
    }.getOrDefault(false)

    private companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/retr0zer07/Music-Play/releases/latest"
        const val UPDATE_DIRECTORY = "updates"
        const val UPDATE_FILE = "sphere-music.apk"
        const val MAX_APK_SIZE = 150L * 1024 * 1024
    }
}

internal fun isNewerVersion(candidate: String, current: String): Boolean {
    fun parts(version: String) = version
        .substringBefore('-')
        .split('.')
        .take(3)
        .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        .plus(listOf(0, 0, 0))
        .take(3)
    val candidateParts = parts(candidate)
    val currentParts = parts(current)
    for (index in candidateParts.indices) {
        if (candidateParts[index] != currentParts[index]) {
            return candidateParts[index] > currentParts[index]
        }
    }
    return false
}
