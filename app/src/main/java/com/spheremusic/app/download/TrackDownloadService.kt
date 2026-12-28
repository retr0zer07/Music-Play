package com.spheremusic.app.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.spheremusic.app.MainActivity
import com.spheremusic.app.R
import com.spheremusic.app.data.OnlineTrack
import com.spheremusic.app.data.TrackDownload
import com.spheremusic.app.data.TrackDownloadState
import com.spheremusic.app.data.TrackDownloader
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Downloads queued tracks one at a time and keeps working while the app is in the background. */
class TrackDownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pending = ArrayDeque<OnlineTrack>()
    private var worker: Job? = null
    private var lastStartId = 0
    private val downloader by lazy { TrackDownloader(applicationContext) }
    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SphereMusic:downloads")
            .apply { setReferenceCounted(false) }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.download_channel), NotificationManager.IMPORTANCE_LOW),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val track = intent?.toTrack()
        startForeground(NOTIFICATION_ID, progressNotification(track?.title.orEmpty(), null))
        if (track != null) pending += track
        if (worker?.isActive != true) worker = serviceScope.launch { drain() }
        return START_NOT_STICKY
    }

    private suspend fun drain() {
        while (true) {
            val track = pending.removeFirstOrNull() ?: break
            if (TrackDownloadState.downloads.value[track.id] == TrackDownload.Queued) download(track)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(lastStartId)
    }

    private suspend fun download(track: OnlineTrack) {
        TrackDownloadState.set(track.id, TrackDownload.Running(null))
        notificationManager.notify(NOTIFICATION_ID, progressNotification(track.title, null))
        wakeLock.acquire(MAX_TRACK_DURATION_MS)
        var shown = -1
        try {
            downloader.download(track) { received, total ->
                val percent = if (total > 0) (received * 100 / total).toInt() else -1
                if (!TrackDownloadState.progress(track.id, percent.takeIf { it >= 0 })) {
                    throw CancellationException("Download cancelled")
                }
                if (percent != shown) {
                    shown = percent
                    notificationManager.notify(
                        NOTIFICATION_ID, progressNotification(track.title, percent.takeIf { it >= 0 }),
                    )
                }
            }
            TrackDownloadState.complete(track.id)
        } catch (error: CancellationException) {
            // A cancelled track must not stop the rest of the queue, but a destroyed service must.
            serviceScope.ensureActive()
        } catch (error: IOException) {
            fail(track, error)
        } catch (error: SecurityException) {
            fail(track, error)
        } catch (error: IllegalArgumentException) {
            fail(track, error)
        } catch (error: IllegalStateException) {
            fail(track, error)
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private fun fail(track: OnlineTrack, error: Exception) {
        Log.e("SphereMusic", "Cannot download ${track.id}", error)
        TrackDownloadState.set(track.id, TrackDownload.Failed)
        notificationManager.notify(
            track.id.hashCode(),
            baseNotification(getString(R.string.download_failed), track.title).setAutoCancel(true).build(),
        )
    }

    private fun progressNotification(title: String, percent: Int?): Notification =
        baseNotification(getString(R.string.download_running), title)
            .setOngoing(true)
            .setProgress(100, percent ?: 0, percent == null)
            .build()

    private fun baseNotification(title: String, text: String): NotificationCompat.Builder =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.sphere_launcher_brand)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

    // Android 15 limits background data work to a few hours per day.
    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        serviceScope.cancel()
        TrackDownloadState.failActive()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun Intent.toTrack(): OnlineTrack? {
        return OnlineTrack(
            id = getStringExtra(EXTRA_ID) ?: return null,
            title = getStringExtra(EXTRA_TITLE).orEmpty(),
            artist = getStringExtra(EXTRA_ARTIST).orEmpty(),
            album = getStringExtra(EXTRA_ALBUM).orEmpty(),
            artworkUrl = getStringExtra(EXTRA_ARTWORK),
            previewUrl = getStringExtra(EXTRA_URL),
            fullTrack = true,
            canDownload = true,
        )
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIFICATION_ID = 8301
        private const val MAX_TRACK_DURATION_MS = 60L * 60 * 1_000
        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ARTIST = "artist"
        private const val EXTRA_ALBUM = "album"
        private const val EXTRA_ARTWORK = "artwork"
        private const val EXTRA_URL = "url"

        fun enqueue(context: Context, track: OnlineTrack) {
            if (!track.canDownload || !TrackDownloadState.enqueue(track.id)) return
            context.startForegroundService(
                Intent(context, TrackDownloadService::class.java)
                    .putExtra(EXTRA_ID, track.id)
                    .putExtra(EXTRA_TITLE, track.title)
                    .putExtra(EXTRA_ARTIST, track.artist)
                    .putExtra(EXTRA_ALBUM, track.album)
                    .putExtra(EXTRA_ARTWORK, track.artworkUrl)
                    .putExtra(EXTRA_URL, track.previewUrl),
            )
        }
    }
}
