package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionMusicClientTest {
    private val extension = MusicExtension(
        id = "personal",
        name = "Mi música",
        description = "",
        iconUrl = null,
        sourceType = "sphere-json",
        searchUrl = "https://music.example/search",
        streamUrl = "https://music.example/stream/{id}",
        canDownload = false,
        enabled = true,
    )

    @Test
    fun parsesAuthorizedExtensionResults() {
        val tracks = ExtensionMusicClient.parseResults(
            extension,
            """{"results":[{"id":"42","title":"Noche","artist":"Sphere","album":"Uno","artworkUrl":"https://music.example/42.jpg"}]}""",
        )

        assertEquals("personal:42", tracks.single().id)
        assertEquals("https://music.example/stream/42", tracks.single().previewUrl)
        assertTrue(tracks.single().fullTrack)
        assertEquals("Mi música", tracks.single().provider)
        assertFalse(tracks.single().canDownload)
    }

    @Test
    fun allowsDownloadsOnlyWhenTheExtensionDeclaresThem() {
        val tracks = ExtensionMusicClient.parseResults(
            extension.copy(canDownload = true),
            """{"results":[{"id":"42","title":"Noche","artist":"Sphere"}]}""",
        )

        assertTrue(tracks.single().canDownload)
    }

    @Test
    fun rejectsInsecureStreamUrls() {
        val tracks = ExtensionMusicClient.parseResults(
            extension,
            """{"results":[{"id":"42","title":"Noche","artist":"Sphere","streamUrl":"http://music.example/42.mp3"}]}""",
        )

        assertTrue(tracks.isEmpty())
    }
}
