package com.auragallery.app.domain.usecase

import com.auragallery.app.domain.repository.IndexingRepository
import javax.inject.Inject

/** Triggers a full rebuild of the on-device CLIP index from scratch. */
class RebuildIndexUseCase @Inject constructor(
    private val indexingRepository: IndexingRepository,
) {
    suspend operator fun invoke(force: Boolean = false) = indexingRepository.requestRebuild(force)
}
