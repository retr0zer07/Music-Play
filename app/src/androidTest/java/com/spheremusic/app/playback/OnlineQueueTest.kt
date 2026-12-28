package com.spheremusic.app.playback

import android.content.ComponentName
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.platform.app.InstrumentationRegistry
import com.spheremusic.app.data.OnlineTrack
import com.spheremusic.app.data.toOnlineSong
import com.spheremusic.app.data.toSong
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineQueueTest {
    @Test fun serviceQueuesSecureOnlineTracksAndKeepsTheirDetails() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val controller = MediaController.Builder(
            context, SessionToken(context, ComponentName(context, PlaybackService::class.java)),
        ).buildAsync().get(10, TimeUnit.SECONDS)
        fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)
        val songs = (1..2).map {
            checkNotNull(
                OnlineTrack(
                    "test:$it", "Tema $it", "Ana", "Disco", null, "https://example.invalid/$it.mp3",
                    fullTrack = true, durationMs = 60_000,
                ).toSong(),
            )
        }
        val insecure = MediaItem.Builder().setMediaId("-5").setRequestMetadata(
            MediaItem.RequestMetadata.Builder().setMediaUri(android.net.Uri.parse("http://example.invalid/a.mp3")).build(),
        ).build()
        try {
            onMain { controller.setMediaItems(songs.map { it.toMediaItem() } + insecure) }
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            var queue = emptyList<Any?>()
            while (queue != songs && System.nanoTime() < deadline) {
                Thread.sleep(50)
                onMain { queue = (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it).toOnlineSong() } }
            }
            assertEquals(songs, queue)
        } finally {
            onMain { controller.clearMediaItems(); controller.release() }
        }
    }
}
