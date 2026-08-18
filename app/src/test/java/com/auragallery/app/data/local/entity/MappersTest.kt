package com.auragallery.app.data.local.entity

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class MappersTest {

    @Test
    fun `FloatArray roundtrips through blob`() {
        val original = FloatArray(EmbeddingEntity.DIM) { it.toFloat() / EmbeddingEntity.DIM }
        val blob = original.toBlob()
        val restored = blob.toFloatArray(EmbeddingEntity.DIM)
        assertArrayEquals(original, restored, 1e-6f)
    }

    @Test
    fun `embedding entity equals ignores byte identity but respects content`() {
        val a = EmbeddingEntity(
            photoId = 1L,
            vector = floatArrayOf(1f, 2f, 3f).toBlob(),
            dim = 3,
            modelVersion = 1,
        )
        val b = EmbeddingEntity(
            photoId = 1L,
            vector = floatArrayOf(1f, 2f, 3f).toBlob(),
            dim = 3,
            modelVersion = 1,
        )
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }
}
