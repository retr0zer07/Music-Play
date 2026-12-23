package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnlineMetadataClientTest {
    @Test
    fun parsesRecordingArtistReleaseAndCover() {
        val json = """
            {
              "recordings": [{
                "title": "Luna",
                "artist-credit": [{"name": "Artista", "artist": {"name": "Artista canónico"}}],
                "releases": [{"id": "release-id", "title": "Álbum"}]
              }]
            }
        """.trimIndent()

        val metadata = parseMusicBrainzMetadata(json)

        assertEquals("Luna", metadata?.title)
        assertEquals("Artista canónico", metadata?.artist)
        assertEquals("Álbum", metadata?.album)
        assertEquals(
            "https://coverartarchive.org/release/release-id/front-500",
            metadata?.artworkUri?.toString(),
        )
    }

    @Test
    fun rejectsIncompleteRecording() {
        assertNull(parseMusicBrainzMetadata("""{"recordings": [{"id": "recording-id"}]}"""))
        assertNull(parseMusicBrainzMetadata("""{"recordings": []}"""))
    }

    @Test
    fun supportsRecordingWithoutRelease() {
        val json = """
            {"recordings": [{"title":"Sencillo","artist-credit":[{"artist":{"name":"Artista"}}]}]}
        """.trimIndent()

        assertEquals("Sencillo", parseMusicBrainzMetadata(json)?.title)
        assertNull(parseMusicBrainzMetadata(json)?.artworkUri)
    }
}
