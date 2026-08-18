package com.auragallery.app.domain.usecase

import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.repository.PhotoRepository
import javax.inject.Inject

/** Moves a photo to the recycle bin (30-day retention). */
class TrashPhotoUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    suspend operator fun invoke(photo: Photo) = photoRepository.markTrashed(photo.id, trashed = true)

    suspend fun restore(photoId: Long) = photoRepository.markTrashed(photoId, trashed = false)

    suspend fun deletePermanently(photoId: Long) = photoRepository.deletePermanently(photoId)

    suspend fun emptyTrash() = photoRepository.emptyTrash()
}
