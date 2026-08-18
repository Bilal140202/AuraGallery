package com.auragallery.app.data.vector

import android.net.Uri
import com.auragallery.app.domain.model.EmbeddingState
import com.auragallery.app.domain.model.Photo
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class LocalVectorIndexTest {

    private val index = LocalVectorIndex()

    @Before fun setUp() { EmbeddingCache.clear() }
    @After fun tearDown() { EmbeddingCache.clear() }

    @Test
    fun `empty candidates returns empty`() = runTest {
        val query = FloatArray(4) { 0.5f }
        val result = index.cosineSearch(query, emptyList(), 10)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `identical query and photo embedding yields top score`() = runTest {
        val photo = makePhoto(1)
        // Both query and photo embedding are pre-normalised L2 unit vectors.
        val embedding = FloatArray(8) { 1f / kotlin.math.sqrt(8f) }
        EmbeddingCache.put(1, embedding)
        val result = index.cosineSearch(embedding, listOf(photo), 10)
        assertEquals(1, result.size)
        // cosine of identical pre-normalized vectors is 1, projected to [0,1] → 1.0
        assertEquals(1.0f, result[0].second, 1e-3f)
    }

    @Test
    fun `top-K is respected`() = runTest {
        val photos = (1..5).map { makePhoto(it.toLong()) }
        val norm = 1f / kotlin.math.sqrt(8f)
        photos.forEach { EmbeddingCache.put(it.id, FloatArray(8) { norm }) }
        val query = FloatArray(8) { norm }
        val result = index.cosineSearch(query, photos, limit = 3)
        assertEquals(3, result.size)
    }

    @Test
    fun `photos without cached embedding get score 0`() = runTest {
        val photo = makePhoto(1)
        val query = FloatArray(4) { 1f }
        val result = index.cosineSearch(query, listOf(photo), 10)
        assertEquals(1, result.size)
        assertEquals(0f, result[0].second, 1e-6f)
    }

    private fun makePhoto(id: Long): Photo = Photo(
        id = id,
        uri = Uri.parse("content://media/$id"),
        displayName = "img-$id.jpg",
        dateTakenSeconds = 1700000000L + id,
        dateAddedSeconds = 1700000000L + id,
        sizeBytes = 1024L,
        width = 100,
        height = 100,
        mimeType = "image/jpeg",
        isVideo = false,
        bucketName = "Camera",
        bucketId = 1,
        embeddingState = EmbeddingState.Indexed,
    )
}
