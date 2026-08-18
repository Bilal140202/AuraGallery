package com.auragallery.app.data.local.entity

import android.net.Uri
import com.auragallery.app.domain.model.Album
import com.auragallery.app.domain.model.EmbeddingState
import com.auragallery.app.domain.model.Photo
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** PhotoEntity <-> domain Photo, plus embedding blob <-> FloatArray. */

fun PhotoEntity.toDomain(): Photo = Photo(
    id = id,
    uri = Uri.parse(uri),
    displayName = displayName,
    dateTakenSeconds = dateTakenSeconds,
    dateAddedSeconds = dateAddedSeconds,
    sizeBytes = sizeBytes,
    width = width,
    height = height,
    mimeType = mimeType,
    isVideo = isVideo,
    bucketName = bucketName,
    bucketId = bucketId,
    embeddingState = EmbeddingState.valueOf(embeddingState),
    durationMillis = durationMillis,
)

fun Photo.toEntity(): PhotoEntity {
    val now = System.currentTimeMillis() / 1000
    return PhotoEntity(
        id = id,
        uri = uri.toString(),
        displayName = displayName,
        dateTakenSeconds = dateTakenSeconds,
        dateAddedSeconds = dateAddedSeconds,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        mimeType = mimeType,
        isVideo = isVideo,
        bucketName = bucketName,
        bucketId = bucketId,
        durationMillis = durationMillis,
        embeddingState = embeddingState.name,
        trashedAtSeconds = null,
        vaultedAtSeconds = null,
    )
}

fun AlbumEntity.toDomain(): Album = Album(
    id = id,
    name = name,
    coverUri = Uri.parse(coverUri),
    photoCount = photoCount,
    type = Album.Type.valueOf(type),
)

fun FloatArray.toBlob(): ByteArray {
    val buffer = ByteBuffer.allocate(size * 4).order(ByteOrder.LITTLE_ENDIAN)
    buffer.asFloatBuffer().put(this)
    return buffer.array()
}

fun ByteArray.toFloatArray(dim: Int): FloatArray {
    val out = FloatArray(dim)
    ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(out)
    return out
}
