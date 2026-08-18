package com.auragallery.app.domain

import android.net.Uri
import com.auragallery.app.domain.model.EmbeddingState
import com.auragallery.app.domain.model.Photo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class PhotoTest {

    private val samplePhoto = Photo(
        id = 42L,
        uri = Uri.parse("content://media/external/images/media/42"),
        displayName = "IMG_20240101_120000.jpg",
        dateTakenSeconds = 1704110400L,
        dateAddedSeconds = 1704110400L,
        sizeBytes = 1_500_000L,
        width = 4032,
        height = 3024,
        mimeType = "image/jpeg",
        isVideo = false,
        bucketName = "Camera",
        bucketId = 100L,
        embeddingState = EmbeddingState.Pending,
    )

    @Test
    fun `aspect ratio computes correctly`() {
        val photo = samplePhoto.copy(width = 1920, height = 1080)
        assertEquals(1920f / 1080f, photo.aspectRatio, 1e-4f)
    }

    @Test
    fun `aspect ratio is 1 when height is 0`() {
        val photo = samplePhoto.copy(width = 100, height = 0)
        assertEquals(1f, photo.aspectRatio, 1e-6f)
    }

    @Test
    fun `embedding state enum has expected values`() {
        val states = EmbeddingState.values().map { it.name }.toSet()
        assertTrue("Pending" in states)
        assertTrue("Indexing" in states)
        assertTrue("Indexed" in states)
        assertTrue("Failed" in states)
        assertTrue("InVault" in states)
        assertTrue("Trashed" in states)
    }
}
