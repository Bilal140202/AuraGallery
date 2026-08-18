package com.auragallery.app.domain.usecase

import com.auragallery.app.domain.model.Photo
import com.auragallery.app.domain.repository.PhotoRepository
import javax.inject.Inject

/** Adds or removes a photo from the biometric-locked vault. */
class VaultPhotoUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    suspend operator fun invoke(photo: Photo) = photoRepository.markVaulted(photo.id, vaulted = true)

    suspend fun unvault(photoId: Long) = photoRepository.markVaulted(photoId, vaulted = false)
}
