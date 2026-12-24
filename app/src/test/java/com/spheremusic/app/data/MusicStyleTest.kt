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
        assertEquals("Rock e indie", musicStyle("Metal / Punk"))
    }

    @Test
    fun keepsCustomGenresAndFallbackReadable() {
        assertEquals("Folk", musicStyle("folk"))
        assertEquals("Sin clasificar", musicStyle(""))
    }
}
