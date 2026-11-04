package com.spheremusic.app.ui

import android.net.Uri
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.spheremusic.app.MusicState
import com.spheremusic.app.data.Playlist
import com.spheremusic.app.data.Song
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PremiumLibraryTest {
    @get:Rule val compose = createComposeRule()

    private val first = Song(1, Uri.EMPTY, "First track", "Sphere", "First album", 10, 120_000, null)
    private val second = Song(2, Uri.EMPTY, "Second track", "Sphere", "Second album", 20, 120_000, null)
    private val source = mutableStateOf(MusicState(
        songs = listOf(first, second), current = first, ready = true, durationMs = 120_000,
        playlists = listOf(Playlist("local", "Evening", listOf(1, 99))),
    ))
    private var compositions = 0
    private var toggles = 0
    private var nextRequests = 0

    private fun showLibrary() {
        compose.setContent {
            val library by rememberLibraryState(source)
            SideEffect { compositions++ }
            SphereTheme {
                SphereApp(
                    state = library, playbackPosition = { source.value.positionMs },
                    notices = emptyFlow(), permission = true, denied = false,
                    onPermission = {}, onSettings = {}, onRefresh = {}, onPlay = { _, _, _ -> },
                    onFavorite = {}, onToggle = { toggles++ }, onNext = { nextRequests++ },
                    onPrevious = {}, onSeek = {}, onShuffle = {}, onRepeat = {}, onQueuePlay = {},
                    onLinkLyrics = {}, onQueueMove = { _, _ -> }, onSongOrder = {}, onLyricsFolder = {},
                    onCreatePlaylist = { _, _ -> }, onRenamePlaylist = { _, _ -> },
                    onDeletePlaylist = {}, onAddToPlaylist = { _, _ -> },
                    onRemoveFromPlaylist = { _, _ -> }, onDeleteSong = {},
                )
            }
        }
    }

    @Test fun progressDoesNotRecomposeLibraryAndMiniPlayerControlsRemainIndependent() {
        showLibrary()
        compose.waitForIdle()
        val initial = compositions
        repeat(10) { tick ->
            compose.runOnIdle { source.value = source.value.copy(positionMs = (tick + 1) * 50L) }
            compose.waitForIdle()
        }
        compose.runOnIdle { assertEquals("Ten progress ticks must cause zero library recompositions", initial, compositions) }
        compose.onNodeWithContentDescription("Reproducir").performClick()
        compose.onNodeWithContentDescription("Siguiente canción").performClick()
        compose.onNodeWithContentDescription("Cerrar reproductor").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, toggles)
            assertEquals(1, nextRequests)
            source.value = source.value.copy(current = second, positionMs = 45_000)
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("En pausa: ${second.title}", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Abrir reproductor").performClick()
        compose.onNodeWithText("Desde tu dispositivo").assertIsDisplayed()
        compose.onNodeWithText("0:45").assertIsDisplayed()
    }

    @Test fun collectionCountsFollowSectionAndPlaylistIgnoresMissingFiles() {
        showLibrary()
        compose.onNodeWithText("2 canciones · En tu dispositivo").assertIsDisplayed()
        compose.onNodeWithText("Álbumes").performClick()
        compose.onNodeWithText("2 álbumes · En tu dispositivo").assertIsDisplayed()
        compose.onNodeWithText(first.album).assertIsDisplayed()
        val cover = compose.onNodeWithContentDescription("Portada de ${second.album}", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals("Album artwork must be square", cover.width, cover.height, 1f)
        compose.onNodeWithText("Playlists").performClick()
        compose.onNodeWithText("1 playlist · Hecha por ti").assertIsDisplayed()
        compose.onNodeWithText("1 canción").assertIsDisplayed()
        compose.onNodeWithText("Evening").performClick()
        compose.onNodeWithText("1 canción · En tu dispositivo").assertIsDisplayed()
        compose.onNodeWithText(second.title).assertDoesNotExist()
    }

    @Test fun searchIsTrimmedAndPlaylistsShowAnExplicitEmptyResult() {
        showLibrary()
        compose.onNode(hasSetTextAction()).performTextInput("  SECOND  ")
        compose.onNodeWithText("1 canción · En tu dispositivo").assertIsDisplayed()
        compose.onNodeWithText(second.title).assertIsDisplayed()
        compose.onNodeWithText("Playlists").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        compose.onNodeWithText("No encontramos playlists").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNodeWithText("Evening").assertIsDisplayed()
    }
}
