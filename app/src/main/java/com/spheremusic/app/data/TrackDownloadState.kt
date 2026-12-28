package com.spheremusic.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface TrackDownload {
    data object Queued : TrackDownload
    data class Running(val percent: Int?) : TrackDownload
    data object Done : TrackDownload
    data object Failed : TrackDownload
}

object TrackDownloadState {
    private val mutableDownloads = MutableStateFlow<Map<String, TrackDownload>>(emptyMap())
    val downloads = mutableDownloads.asStateFlow()
    private val mutableCompleted = MutableStateFlow(0)
    val completed = mutableCompleted.asStateFlow()

    /** Returns false when the track is already waiting, downloading or saved. */
    internal fun enqueue(id: String): Boolean {
        val current = downloads.value[id]
        if (current != null && current != TrackDownload.Failed) return false
        set(id, TrackDownload.Queued)
        return true
    }

    fun cancel(id: String) {
        mutableDownloads.update { all ->
            if (all[id] is TrackDownload.Queued || all[id] is TrackDownload.Running) all - id else all
        }
    }

    /** Aligns finished downloads with the files that still exist, leaving active ones untouched. */
    fun syncSaved(ids: Collection<String>, saved: Set<String>) {
        mutableDownloads.update { all ->
            all.filterNot { (id, status) -> status == TrackDownload.Done && id in ids && id !in saved } +
                saved.filter { it !in all }.associateWith { TrackDownload.Done }
        }
    }

    internal fun set(id: String, status: TrackDownload) = mutableDownloads.update { it + (id to status) }

    internal fun failActive() {
        mutableDownloads.update { all ->
            all.mapValues { (_, status) ->
                if (status is TrackDownload.Queued || status is TrackDownload.Running) TrackDownload.Failed else status
            }
        }
    }

    /** Returns false once the user cancelled the download. */
    internal fun progress(id: String, percent: Int?): Boolean {
        mutableDownloads.update { all ->
            if (all[id] is TrackDownload.Running) all + (id to TrackDownload.Running(percent)) else all
        }
        return downloads.value[id] is TrackDownload.Running
    }

    internal fun complete(id: String) {
        set(id, TrackDownload.Done)
        mutableCompleted.update { it + 1 }
    }
}
