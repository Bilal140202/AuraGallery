package com.auragallery.app.domain.repository

import com.auragallery.app.domain.model.IndexingStatus
import kotlinx.coroutines.flow.Flow

interface IndexingRepository {
    fun observeStatus(): Flow<IndexingStatus>
    suspend fun requestRebuild(force: Boolean)
    suspend fun updateStatus(status: IndexingStatus)
    suspend fun recordProgress(processed: Int, total: Int)
}
