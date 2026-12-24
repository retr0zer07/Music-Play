package com.spheremusic.app.data

import java.net.URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun readsReleaseTagFromRedirectedUrl() {
        assertEquals(
            "v0.2.5",
            releaseTagFromUrl(URL("https://github.com/retr0zer07/Music-Play/releases/tag/v0.2.5")),
        )
    }

    @Test
    fun newerSemanticVersionIsAccepted() {
        assertTrue(isNewerVersion("0.2.0", "0.1.9"))
        assertTrue(isNewerVersion("1.0.0", "0.9.9"))
        assertTrue(isNewerVersion("0.1.10", "0.1.9"))
    }

    @Test
    fun sameOrOlderVersionIsRejected() {
        assertFalse(isNewerVersion("0.1.9", "0.1.9"))
        assertFalse(isNewerVersion("0.1.8", "0.1.9"))
        assertFalse(isNewerVersion("0.0.99", "0.1.0"))
    }
}
