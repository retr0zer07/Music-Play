package com.spheremusic.app.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import java.io.File

/** Adds a disk cache, a longer buffer and patient retries for network audio. Local files bypass the cache. */
@OptIn(UnstableApi::class)
internal fun ExoPlayer.Builder.withStreaming(context: Context): ExoPlayer.Builder {
    val network = CacheDataSource.Factory()
        .setCache(StreamCache.get(context))
        .setUpstreamDataSourceFactory(
            DefaultHttpDataSource.Factory()
                .setUserAgent("SphereMusic/0.2.0 Android")
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(15_000),
        )
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    return setMediaSourceFactory(
        DefaultMediaSourceFactory(DefaultDataSource.Factory(context, network))
            .setLoadErrorHandlingPolicy(StreamingErrorPolicy()),
    ).setLoadControl(
        // ExoPlayer starts loading the next track once the current one is buffered to its end.
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(60_000, 120_000, 1_500, 4_000)
            .build(),
    )
}

@OptIn(UnstableApi::class)
private object StreamCache {
    private const val MAX_BYTES = 512L * 1024 * 1024
    private var cache: SimpleCache? = null

    // SimpleCache allows a single instance per folder, even if the service is recreated.
    @Synchronized
    fun get(context: Context): SimpleCache = cache ?: SimpleCache(
        File(context.cacheDir, "streams"),
        LeastRecentlyUsedCacheEvictor(MAX_BYTES),
        StandaloneDatabaseProvider(context.applicationContext),
    ).also { cache = it }
}

@OptIn(UnstableApi::class)
private class StreamingErrorPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getMinimumLoadableRetryCount(dataType: Int): Int = NETWORK_RETRIES

    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val status = (loadErrorInfo.exception as? HttpDataSource.InvalidResponseCodeException)?.responseCode
        val permanent = status != null && status in 400..499 && status != 408 && status != 429
        val local = loadErrorInfo.loadEventInfo.dataSpec.uri.scheme != "https"
        return if (permanent || (local && loadErrorInfo.errorCount > DEFAULT_MIN_LOADABLE_RETRY_COUNT)) C.TIME_UNSET
            else super.getRetryDelayMsFor(loadErrorInfo)
    }

    private companion object {
        const val NETWORK_RETRIES = 8
    }
}
