package com.auragallery.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorMathTest {

    @Test
    fun `dot product of orthogonal vectors is zero`() {
        val a = floatArrayOf(1f, 0f, 0f)
        val b = floatArrayOf(0f, 1f, 0f)
        assertEquals(0f, VectorMath.dot(a, b), 1e-6f)
    }

    @Test
    fun `L2 norm of unit vector is one`() {
        val v = floatArrayOf(0.6f, 0.8f)
        assertEquals(1f, VectorMath.l2Norm(v), 1e-6f)
    }

    @Test
    fun `normalizeL2 produces a unit vector`() {
        val v = floatArrayOf(3f, 4f)
        val out = VectorMath.normalizeL2(v)
        assertEquals(1f, VectorMath.l2Norm(out), 1e-6f)
    }

    @Test
    fun `cosine of identical vectors is one`() {
        val v = floatArrayOf(1f, 2f, 3f, 4f, 5f)
        assertEquals(1f, VectorMath.cosine(v, v), 1e-5f)
    }

    @Test
    fun `cosine of opposite vectors is negative one`() {
        val v = floatArrayOf(1f, 2f, 3f)
        val w = floatArrayOf(-1f, -2f, -3f)
        assertEquals(-1f, VectorMath.cosine(v, w), 1e-5f)
    }

    @Test
    fun `cosine of orthogonal vectors is zero`() {
        val v = floatArrayOf(1f, 0f)
        val w = floatArrayOf(0f, 1f)
        assertEquals(0f, VectorMath.cosine(v, w), 1e-6f)
    }

    @Test
    fun `cosinePreNormalized matches cosine for unit vectors`() {
        val v = VectorMath.normalizeL2(floatArrayOf(1f, 2f, 3f, 4f, 5f))
        val w = VectorMath.normalizeL2(floatArrayOf(2f, 3f, 1f, 5f, 4f))
        val expected = VectorMath.cosine(v, w)
        val actual = VectorMath.cosinePreNormalized(v, w)
        assertEquals(expected, actual, 1e-5f)
    }

    @Test
    fun `zero vector has zero cosine`() {
        val zero = FloatArray(8)
        val v = floatArrayOf(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f)
        assertEquals(0f, VectorMath.cosine(zero, v), 1e-6f)
    }

    @Test
    fun `tokenizer produces fixed-length padded output`() {
        val tokens = ClipTokenizer.tokenize("hello world")
        assertEquals(ClipTokenizer.MAX_LEN, tokens.size)
    }

    @Test
    fun `tokenizer always starts with BOS and ends with EOS`() {
        val tokens = ClipTokenizer.tokenize("red shoes")
        assertEquals(ClipTokenizer.BOS, tokens.first())
        // find first non-BOS, non-PAD token, then check EOS follows
        val lastNonPad = tokens.indexOfLast { it != ClipTokenizer.PAD }
        assertTrue(lastNonPad >= 0)
        assertEquals(ClipTokenizer.EOS, tokens[lastNonPad])
    }

    @Test
    fun `tokenizer is deterministic`() {
        val a = ClipTokenizer.tokenize("red shoes").toList()
        val b = ClipTokenizer.tokenize("red shoes").toList()
        assertEquals(a, b)
    }

    @Test
    fun `empty input returns all PAD`() {
        // Per the implementation, an empty/blank input short-circuits to all-PAD
        // (no BOS/EOS markers), which lets the text encoder skip work entirely.
        val tokens = ClipTokenizer.tokenize("")
        for (i in tokens.indices) {
            assertEquals("token at index $i should be PAD", ClipTokenizer.PAD, tokens[i])
        }
    }
}
