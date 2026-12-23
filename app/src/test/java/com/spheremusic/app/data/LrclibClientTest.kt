package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrclibClientTest {
    @Test
    fun extractsAndDecodesSyncedLyrics() {
        val json = """{"syncedLyrics":"[00:01.00]Una \"voz\" \u266a\nSegunda línea"}"""

        assertEquals(
            "[00:01.00]Una \"voz\" ♪\nSegunda línea",
            extractJsonString(json, "syncedLyrics"),
        )
    }

    @Test
    fun returnsNullForNullOrMissingLyrics() {
        assertNull(extractJsonString("""{"syncedLyrics":null}""", "syncedLyrics"))
        assertNull(extractJsonString("""{"plainLyrics":"Texto"}""", "syncedLyrics"))
    }

    @Test
    fun doesNotReadEscapedValueAsTermination() {
        val json = """{"plainLyrics":"Línea con barra \\\\ y salto\nfinal"}"""

        assertEquals("Línea con barra \\\\ y salto\nfinal", extractJsonString(json, "plainLyrics"))
    }
}
