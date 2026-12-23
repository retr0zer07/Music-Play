package com.spheremusic.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SpotifyPlaylist(val id: String, val name: String, val tracks: List<SpotifyTrack>)
data class SpotifyTrack(val title: String, val artist: String)

object SpotifyAuth {
    const val REDIRECT_URI = "spheremusic://spotify-callback"
    const val SCOPES = "playlist-read-private playlist-read-collaborative"

    fun authorizationUrl(context: Context, clientId: String): Uri {
        val verifier = randomVerifier()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("verifier", verifier)
            .apply()
        return Uri.Builder()
            .scheme("https")
            .authority("accounts.spotify.com")
            .path("authorize")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge(verifier))
            .build()
    }

    suspend fun exchange(context: Context, clientId: String, code: String): String = withContext(Dispatchers.IO) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val verifier = preferences.getString("verifier", null)
            ?: throw IOException("Spotify login expired")
        val body = "grant_type=authorization_code" +
            "&code=${encode(code)}&redirect_uri=${encode(REDIRECT_URI)}" +
            "&client_id=${encode(clientId)}&code_verifier=${encode(verifier)}"
        val json = requestToken(body)
        extractJsonString(json, "access_token")?.also {
            preferences.edit().putString("access_token", it).remove("verifier").apply()
        } ?: throw IOException("Spotify response did not contain an access token")
    }

    fun accessToken(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("access_token", null)

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun requestToken(body: String): String {
        val connection = (URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        connection.outputStream.use { it.write(body.toByteArray()) }
        if (connection.responseCode !in 200..299) throw IOException("Spotify token request failed")
        return connection.inputStream.bufferedReader().use { it.readText() }
    }

    private fun randomVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun challenge(verifier: String): String =
        Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
    private const val PREFS = "sphere_spotify"
}

class SpotifyImporter(private val token: String) {
    suspend fun playlists(): List<SpotifyPlaylist> = withContext(Dispatchers.IO) {
        val playlistsJson = fetch("https://api.spotify.com/v1/me/playlists?limit=50")
        val firstItems = firstJsonArray(playlistsJson, "items")
        parseObjects(firstItems).mapNotNull { item ->
            val id = extractJsonString(item, "id") ?: return@mapNotNull null
            val name = extractJsonString(item, "name") ?: "Spotify playlist"
            SpotifyPlaylist(id, name, tracks(id))
        }
    }

    private suspend fun tracks(id: String): List<SpotifyTrack> {
        val json = fetch("https://api.spotify.com/v1/playlists/$id/tracks?limit=100")
        return parseObjects(firstJsonArray(json, "items")).mapNotNull { item ->
            val track = firstJsonObject(item, "track") ?: return@mapNotNull null
            val title = extractJsonString(track, "name") ?: return@mapNotNull null
            val artist = firstJsonArray(track, "artists")?.let(::parseObjects)?.firstOrNull()
                ?.let { extractJsonString(it, "name") }.orEmpty()
            SpotifyTrack(title, artist)
        }
    }

    private fun fetch(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
        }
        if (connection.responseCode !in 200..299) throw IOException("Spotify request failed")
        return connection.inputStream.bufferedReader().use { it.readText() }
    }

    private fun firstJsonArray(json: String, key: String): String {
        val start = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[").find(json)?.range?.last() ?: return "[]"
        return readContainer(json, start, '[', ']') ?: "[]"
    }

    private fun firstJsonObject(json: String, key: String): String? {
        val start = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\{").find(json)?.range?.last() ?: return null
        return readContainer(json, start, '{', '}')
    }

    private fun parseObjects(array: String): List<String> {
        val result = mutableListOf<String>()
        var index = 0
        while (index < array.length) {
            if (array[index] == '{') {
                val objectText = readContainer(array, index, '{', '}') ?: break
                result += objectText
                index += objectText.length
            } else index++
        }
        return result
    }

    private fun readContainer(text: String, start: Int, open: Char, close: Char): String? {
        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until text.length) {
            val char = text[index]
            if (inString) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == '"') inString = false
            } else when (char) {
                '"' -> inString = true
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return text.substring(start, index + 1)
                }
            }
        }
        return null
    }
}
