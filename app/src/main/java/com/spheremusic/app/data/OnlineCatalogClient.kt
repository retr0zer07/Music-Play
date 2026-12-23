package com.spheremusic.app.data

import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object OnlineCatalogClient {
    suspend fun search(query: String): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val uri = Uri.Builder()
            .scheme("https")
            .authority("itunes.apple.com")
            .path("search")
            .appendQueryParameter("term", clean)
            .appendQueryParameter("entity", "song")
            .appendQueryParameter("media", "music")
            .appendQueryParameter("limit", "30")
            .build()
        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SphereMusic/0.1.8 Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("Search returned ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { it.readUpTo(524_289) }
            check(bytes.size <= 524_288) { "Search response too large" }
            OnlineTrackJson.parseSearch(bytes.toString(Charsets.UTF_8))
        } finally {
            connection.disconnect()
        }
    }
}
