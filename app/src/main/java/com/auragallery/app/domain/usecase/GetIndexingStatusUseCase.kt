package com.auragallery.app.domain.usecase

import com.auragallery.app.domain.model.IndexingStatus
import com.auragallery.app.domain.repository.IndexingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetIndexingStatusUseCase @Inject constructor(
    private val indexingRepository: IndexingRepository,
) {
    operator fun invoke(): Flow<IndexingStatus> = indexingRepository.observeStatus()
}
