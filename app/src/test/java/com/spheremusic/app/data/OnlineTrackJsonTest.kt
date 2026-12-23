package com.spheremusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineTrackJsonTest {
    @Test
    fun parsesPreviewTracksAndUpgradesArtwork() {
        val json = """{"results":[{"trackId":12,"trackName":"Neon","artistName":"Sphere","collectionName":"Luz","artworkUrl100":"https://img/100x100.jpg","previewUrl":"https://preview/a.m4a"}]}"""

        val track = OnlineTrackJson.parseSearch(json).single()

        assertEquals("12", track.id)
        assertEquals("Neon", track.title)
        assertEquals("https://img/600x600.jpg", track.artworkUrl)
        assertEquals("https://preview/a.m4a", track.previewUrl)
    }

    @Test
    fun ignoresResultsWithoutPreview() {
        val json = """{"results":[{"trackId":12,"trackName":"No preview","artistName":"Sphere"}]}"""

        assertEquals(0, OnlineTrackJson.parseSearch(json).size)
    }
}
