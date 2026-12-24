package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionRegistryParserTest {
    @Test
    fun convertsGitHubBlobUrlToRawUrl() {
        assertEquals(
            "https://raw.githubusercontent.com/mornyeapp/Mornye-Extension/main/registry.json",
            ExtensionRegistryParser.normalizeUrl(
                "https://github.com/mornyeapp/Mornye-Extension/blob/main/registry.json",
            ),
        )
    }

    @Test
    fun detectsPackagesWithoutExecutingThem() {
        val registry = ExtensionRegistryParser.parse(
            "https://example.com/registry.json",
            """{"extensions":[{"id":"youtube","display_name":"YouTube","description":"Provider","download_url":"https://example.com/youtube.sflx"}]}""",
        )

        assertFalse(registry.extensions.single().compatible)
        assertEquals("sflx", registry.extensions.single().sourceType)
    }

    @Test
    fun acceptsSphereJsonSearchEndpoints() {
        val registry = ExtensionRegistryParser.parse(
            "https://example.com/registry.json",
            """{"extensions":[{"id":"personal","display_name":"Personal","endpoints":{"search":"https://music.example/search","stream":"https://music.example/stream/{id}","download":false}}]}""",
            setOf("personal"),
        )

        assertTrue(registry.extensions.single().compatible)
        assertTrue(registry.extensions.single().enabled)
    }
}
