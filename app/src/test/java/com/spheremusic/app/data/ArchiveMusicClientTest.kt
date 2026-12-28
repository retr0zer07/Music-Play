package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveMusicClientTest {
    @Test
    fun groupsVersionsOfTheSameSongAndPrefersMp3() {
        val tracks = ArchiveMusicClient.parseTracks("disco", item(
            """{"name":"01 Uno.flac","format":"Flac","title":"Uno","artist":"Ana","length":"61.5"},
               {"name":"01 Uno.mp3","format":"VBR MP3","original":"01 Uno.flac","length":"01:01"},
               {"name":"01 Uno.png","format":"PNG","original":"01 Uno.flac"},
               {"name":"cd2/02_Dos #2.mp3","format":"VBR MP3","length":"1:00:05"}""",
        ))

        assertEquals(listOf("Uno", "02 Dos #2"), tracks.map { it.title })
        assertEquals(listOf("Ana", "Sello"), tracks.map { it.artist })
        assertEquals(listOf(61_000L, 3_605_000L), tracks.map { it.durationMs })
        assertEquals("https://archive.org/download/disco/01%20Uno.mp3", tracks[0].previewUrl)
        assertEquals("https://archive.org/download/disco/cd2/02_Dos%20%232.mp3", tracks[1].previewUrl)
        assertTrue(tracks.all { it.fullTrack && it.canDownload })
    }

    @Test
    fun listsSongsOnceWhenEveryFormatIsAnOriginal() {
        val tracks = ArchiveMusicClient.parseTracks("disco", item(
            """{"name":"flac/1.flac","format":"Flac","title":"Uno","length":"168.2"},
               {"name":"mp3/1.mp3","format":"VBR MP3","title":"Uno","length":"168.0"},
               {"name":"mp3/2.mp3","format":"VBR MP3","title":"Uno","length":"300"}""",
        ))

        assertEquals(listOf("archive:disco/mp3/1.mp3", "archive:disco/mp3/2.mp3"), tracks.map { it.id })
    }

    @Test
    fun respectsStreamOnlyAndRestrictedItems() {
        val file = """{"name":"a.mp3","format":"VBR MP3"}"""

        assertFalse(ArchiveMusicClient.parseTracks("x", item(file, """["etree","stream_only"]""")).single().canDownload)
        assertTrue(ArchiveMusicClient.parseTracks("x", item("""{"name":"a.mp3","format":"VBR MP3","private":"true"}""")).isEmpty())
        assertTrue(
            ArchiveMusicClient.parseTracks(
                "x", """{"metadata":{"access-restricted-item":"true"},"files":[$file]}""",
            ).isEmpty(),
        )
    }

    @Test
    fun removesSearchSyntaxAndRanksMatchingSongsFirst() {
        val terms = ArchiveMusicClient.searchTerms("  Canción) OR title:(x* ")
        assertEquals(listOf("canción", "or", "title", "x"), terms)
        assertTrue(ArchiveMusicClient.searchTerms("()*").isEmpty())

        val tracks = ArchiveMusicClient.parseTracks("d", item(
            """{"name":"a.mp3","format":"VBR MP3","title":"Otra"},{"name":"b.mp3","format":"VBR MP3","title":"Mi Canción"}""",
        ))
        assertEquals("Mi Canción", ArchiveMusicClient.rank(tracks, listOf("canción")).first().title)
    }

    private fun item(files: String, collection: String = "\"netlabels\"") =
        """{"metadata":{"title":"Disco","creator":"Sello","collection":$collection},"files":[$files]}"""
}
