package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicStyleTest {
    @Test
    fun combinesRelatedGenresIntoStyles() {
        assertEquals("Rock e indie", musicStyle("Alternative Rock"))
        assertEquals("Urbano", musicStyle("Hip-Hop/Rap"))
        assertEquals("Electrónica", musicStyle("Deep House"))
        assertEquals("Latino", musicStyle("Reggaeton"))
    }

    @Test
    fun keepsCustomGenresAndFallbackReadable() {
        assertEquals("Folk", musicStyle("folk"))
        assertEquals("Tus favoritos", musicStyle(""))
    }
}
