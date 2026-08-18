package com.auragallery.app.domain.model

import androidx.compose.runtime.Immutable

/** Live progress of the on-device indexing pipeline. */
@Immutable
data class IndexingStatus(
    val state: State,
    val processed: Int,
    val total: Int,
    val lastError: String? = null,
) {
    val progress: Float get() = if (total == 0) 0f else processed.toFloat() / total
    val isComplete: Boolean get() = state == State.Idle && total > 0 && processed == total
    val isRunning: Boolean get() = state == State.Running

    enum class State { Idle, Running, PausedCharging, PausedBattery, Failed }

    companion object {
        val Empty = IndexingStatus(State.Idle, 0, 0)
    }
}
