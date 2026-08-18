package com.auragallery.app.domain.usecase

import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Streams the user's entire local photo library (excluding trashed and vaulted items),
 * grouped by capture date.
 *
 * Used by the gallery grid.
 */
class GetGalleryUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    operator fun invoke(): Flow<List<Photo>> = photoRepository.observeGalleryPhotos()

    /** Same as invoke, but returns trashed items instead. */
    fun trashed(): Flow<List<Photo>> = photoRepository.observeTrashedPhotos()

    /** Same as invoke, but returns vaulted items. */
    fun vault(): Flow<List<Photo>> = photoRepository.observeVaultedPhotos()
}
