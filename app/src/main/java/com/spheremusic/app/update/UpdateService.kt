package com.spheremusic.app.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.spheremusic.app.BuildConfig
import com.spheremusic.app.MainActivity
import com.spheremusic.app.R
import com.spheremusic.app.data.AppRelease
import com.spheremusic.app.data.AppUpdater
import com.spheremusic.app.data.UpdateServiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class UpdateService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var operation: Job? = null
    private val updater by lazy { AppUpdater(applicationContext) }
    private val notificationManager by lazy {
        getSystemService(NotificationManager::class.java)
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        operation?.cancel()
        operation = serviceScope.launch {
            when (action) {
                ACTION_CHECK -> checkForUpdate(startId)
                ACTION_DOWNLOAD -> {
                    val release = AppRelease(
                        version = intent.getStringExtra(EXTRA_VERSION).orEmpty(),
                        notes = intent.getStringExtra(EXTRA_NOTES).orEmpty(),
                        apkUrl = intent.getStringExtra(EXTRA_URL).orEmpty(),
                    )
                    if (release.version.isNotBlank() && release.apkUrl.isNotBlank()) {
                        downloadUpdate(release, startId)
                    } else fail(R.string.app_update_download_error, startId)
                }
                else -> Unit
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun checkForUpdate(startId: Int) {
        UpdateServiceState.update { status ->
            status.copy(checking = true, downloading = false, error = null, downloadedApk = null)
        }
        startForeground(NOTIFICATION_ID, notification(R.string.app_update_checking, 0, true))
        try {
            val release = updater.latestRelease(BuildConfig.VERSION_NAME)
            UpdateServiceState.update { it.copy(checking = false, checked = true, release = release) }
            if (release == null) {
                completeNotification(R.string.app_update_current)
            } else {
                completeNotification(R.string.app_update_available_short)
            }
        } catch (error: java.io.IOException) {
            fail(R.string.app_update_error, startId)
        } catch (error: SecurityException) {
            fail(R.string.app_update_error, startId)
        }
    }

    private suspend fun downloadUpdate(release: AppRelease, startId: Int) {
        UpdateServiceState.update {
            it.copy(
                checking = false,
                downloading = true,
                progress = 0,
                indeterminate = true,
                release = release,
                downloadedApk = null,
                error = null,
            )
        }
        startForeground(NOTIFICATION_ID, notification(R.string.app_update_downloading, 0, true))
        try {
            val apk = updater.download(release) { downloaded, total ->
                val progress = if (total > 0) ((downloaded * 100) / total).coerceIn(0, 100).toInt() else 0
                UpdateServiceState.update {
                    it.copy(progress = progress, indeterminate = total <= 0)
                }
                notificationManager.notify(
                    NOTIFICATION_ID,
                    notification(R.string.app_update_downloading, progress, total <= 0),
                )
            }
            UpdateServiceState.update {
                it.copy(downloading = false, progress = 100, indeterminate = false, downloadedApk = apk)
            }
            completeNotification(R.string.app_update_ready)
        } catch (error: java.io.IOException) {
            fail(R.string.app_update_download_error, startId)
        } catch (error: SecurityException) {
            fail(R.string.app_update_download_error, startId)
        }
    }

    private fun fail(message: Int, startId: Int) {
        UpdateServiceState.update {
            it.copy(checking = false, downloading = false, indeterminate = true, error = message)
        }
        completeNotification(message)
        stopSelf(startId)
    }

    private fun completeNotification(message: Int) {
        notificationManager.notify(NOTIFICATION_ID, notification(message, 0, false, completed = true))
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun notification(
        title: Int,
        progress: Int,
        indeterminate: Boolean,
        completed: Boolean = false,
    ): Notification {
        val intent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.sphere_launcher_brand)
            .setContentTitle(getString(title))
            .setContentText(getString(R.string.app_update_background_help))
            .setContentIntent(intent)
            .setOnlyAlertOnce(true)
            .setOngoing(!completed)
            .setAutoCancel(completed)
            .apply {
                if (!completed) setProgress(100, progress, indeterminate)
            }
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.app_update_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "updates"
        private const val NOTIFICATION_ID = 8201
        private const val ACTION_CHECK = "com.spheremusic.app.update.CHECK"
        private const val ACTION_DOWNLOAD = "com.spheremusic.app.update.DOWNLOAD"
        private const val EXTRA_VERSION = "version"
        private const val EXTRA_NOTES = "notes"
        private const val EXTRA_URL = "url"

        fun check(context: Context) {
            start(context, Intent(context, UpdateService::class.java).setAction(ACTION_CHECK))
        }

        fun download(context: Context, release: AppRelease) {
            start(
                context,
                Intent(context, UpdateService::class.java)
                    .setAction(ACTION_DOWNLOAD)
                    .putExtra(EXTRA_VERSION, release.version)
                    .putExtra(EXTRA_NOTES, release.notes)
                    .putExtra(EXTRA_URL, release.apkUrl),
            )
        }

        private fun start(context: Context, intent: Intent) {
            context.startForegroundService(intent)
        }
    }
}
