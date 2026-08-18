package com.auragallery.app.data.repository

import com.auragallery.app.data.local.dao.IndexingStateDao
import com.auragallery.app.data.local.entity.IndexingStateEntity
import com.auragallery.app.domain.model.IndexingStatus
import com.auragallery.app.domain.repository.IndexingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IndexingRepositoryImpl @Inject constructor(
    private val dao: IndexingStateDao,
) : IndexingRepository {

    override fun observeStatus(): Flow<IndexingStatus> = dao.observe().map { entity ->
        entity?.toStatus() ?: IndexingStatus.Empty
    }

    override suspend fun requestRebuild(force: Boolean) {
        val current = dao.get()
        val updated = (current ?: defaultEntity()).copy(
            state = IndexingStatus.State.Idle.name,
            processed = 0,
            total = 0,
            lastError = null,
            updatedAtSeconds = System.currentTimeMillis() / 1000,
        )
        dao.upsert(updated)
    }

    override suspend fun updateStatus(status: IndexingStatus) {
        dao.upsert(status.toEntity())
    }

    override suspend fun recordProgress(processed: Int, total: Int) {
        val current = dao.get() ?: defaultEntity()
        dao.upsert(
            current.copy(
                processed = processed,
                total = total,
                updatedAtSeconds = System.currentTimeMillis() / 1000,
            )
        )
    }

    private fun IndexingStatus.toEntity() = IndexingStateEntity(
        id = IndexingStateEntity.SINGLETON_ID,
        state = state.name,
        processed = processed,
        total = total,
        lastError = lastError,
        updatedAtSeconds = System.currentTimeMillis() / 1000,
    )

    private fun IndexingStateEntity.toStatus() = IndexingStatus(
        state = runCatching { IndexingStatus.State.valueOf(state) }.getOrDefault(IndexingStatus.State.Idle),
        processed = processed,
        total = total,
        lastError = lastError,
    )

    private fun defaultEntity() = IndexingStateEntity(
        id = IndexingStateEntity.SINGLETON_ID,
        state = IndexingStatus.State.Idle.name,
        processed = 0,
        total = 0,
        updatedAtSeconds = System.currentTimeMillis() / 1000,
    )
}
