package com.spheremusic.app.data

import android.content.Context
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class MusicExtension(
    val id: String,
    val name: String,
    val description: String,
    val iconUrl: String?,
    val sourceType: String,
    val searchUrl: String?,
    val streamUrl: String?,
    val canDownload: Boolean,
    val enabled: Boolean,
) {
    val compatible: Boolean
        get() = searchUrl != null && sourceType == "sphere-json"
}

data class ExtensionRegistry(
    val url: String,
    val extensions: List<MusicExtension>,
)

object ExtensionRegistryParser {
    fun parse(url: String, json: String, enabled: Set<String> = emptySet()): ExtensionRegistry {
        if (json.length > MAX_REGISTRY_BYTES / 2) throw IllegalArgumentException("Registry is too large")
        val root = JSONObject(json)
        val items = root.optJSONArray("extensions") ?: throw JSONException("Missing extensions array")
        val extensions = (0 until items.length())
            .asSequence()
            .map(items::getJSONObject)
            .take(MAX_EXTENSIONS)
            .mapNotNull { item -> parseExtension(item, enabled) }
            .toList()
        return ExtensionRegistry(url, extensions)
    }

    internal fun normalizeUrl(input: String): String {
        val url = URL(input.trim())
        require(url.protocol == "https") { "Only HTTPS registries are supported" }
        if (url.host.equals("github.com", true) && url.path.contains("/blob/")) {
            val path = url.path.replaceFirst("/blob/", "/")
            return "https://raw.githubusercontent.com$path"
        }
        return url.toString()
    }

    private fun parseExtension(item: JSONObject, enabled: Set<String>): MusicExtension? {
        val id = item.optString("id").trim().takeIf(String::isNotEmpty) ?: return null
        val endpoints = item.optJSONObject("endpoints")
        val packageUrl = item.optString("download_url")
        return MusicExtension(
            id = id,
            name = item.optString("display_name").ifBlank { item.optString("name").ifBlank { id } }
                .take(80),
            description = item.optString("description").take(240),
            iconUrl = item.optString("icon_url").takeIf(::isHttpsUrl),
            sourceType = if (endpoints != null) "sphere-json" else
                packageUrl.substringAfterLast('.').lowercase().ifBlank { "unknown" },
            searchUrl = endpoints?.optString("search")?.takeIf(::isHttpsUrl),
            streamUrl = endpoints?.optString("stream")?.takeIf(::isHttpsUrl),
            canDownload = endpoints?.optBoolean("download", false) == true,
            enabled = id in enabled,
        )
    }

    internal fun isHttpsUrl(value: String): Boolean = runCatching {
        URL(value).protocol == "https"
    }.getOrDefault(false)

    private const val MAX_EXTENSIONS = 100
    internal const val MAX_REGISTRY_BYTES = 2 * 1024 * 1024
}

class ExtensionRegistryStore(private val context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun saved(): ExtensionRegistry? =
        preferences.getString(KEY_JSON, null)?.let { json ->
            runCatching {
                ExtensionRegistryParser.parse(
                    preferences.getString(KEY_URL, "").orEmpty(),
                    json,
                    enabledIds(),
                )
            }.getOrNull()
        }

    suspend fun add(input: String): ExtensionRegistry = withContext(Dispatchers.IO) {
        val url = ExtensionRegistryParser.normalizeUrl(input)
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "SphereMusic/0.2.0 Android")
            if (connection.responseCode !in 200..299) {
                throw IOException("Registry returned ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { it.readUpTo(ExtensionRegistryParser.MAX_REGISTRY_BYTES + 1) }
            if (bytes.size > ExtensionRegistryParser.MAX_REGISTRY_BYTES) {
                throw IOException("Registry is too large")
            }
            val json = bytes.toString(Charsets.UTF_8)
            val registry = ExtensionRegistryParser.parse(url, json, enabledIds())
            if (registry.extensions.isEmpty()) throw IOException("Registry has no extensions")
            if (!preferences.edit()
                .putString(KEY_URL, url)
                .putString(KEY_JSON, json)
                .commit()
            ) {
                throw IOException("Cannot save registry")
            }
            registry
        } finally {
            connection.disconnect()
        }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val ids = enabledIds().toMutableSet()
        if (enabled) ids += id else ids -= id
        preferences.edit().putStringSet(KEY_ENABLED, ids).apply()
    }

    fun remove() {
        preferences.edit().remove(KEY_URL).remove(KEY_JSON).remove(KEY_ENABLED).apply()
    }

    private fun enabledIds(): Set<String> =
        preferences.getStringSet(KEY_ENABLED, emptySet()).orEmpty()

    private companion object {
        const val PREFERENCES_NAME = "sphere_extensions"
        const val KEY_URL = "registry_url"
        const val KEY_JSON = "registry_json"
        const val KEY_ENABLED = "enabled"
    }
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
