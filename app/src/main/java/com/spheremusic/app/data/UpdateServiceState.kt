package com.spheremusic.app.data

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UpdateServiceStatus(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val checked: Boolean = false,
    val progress: Int = 0,
    val indeterminate: Boolean = true,
    val release: AppRelease? = null,
    val downloadedApk: File? = null,
    val error: Int? = null,
)

object UpdateServiceState {
    private val mutableStatus = MutableStateFlow(UpdateServiceStatus())
    val status = mutableStatus.asStateFlow()

    internal fun update(transform: (UpdateServiceStatus) -> UpdateServiceStatus) {
        mutableStatus.value = transform(mutableStatus.value)
    }

    fun clearRelease() {
        update { UpdateServiceStatus() }
    }
}
