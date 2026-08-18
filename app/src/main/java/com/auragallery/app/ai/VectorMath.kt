package com.auragallery.app.ai

import kotlin.math.sqrt

/**
 * CPU-only cosine similarity and vector math helpers.
 *
 * Everything in this file is allocation-free in the inner loop and runs
 * on plain FloatArrays. The TFLite encoders allocate their own buffers
 * via the Interpreter API; these helpers operate on the resulting arrays
 * once the interpreter has run.
 */
object VectorMath {

    fun dot(a: FloatArray, b: FloatArray): Float {
        val len = minOf(a.size, b.size)
        var sum = 0f
        var i = 0
        while (i < len) { sum += a[i] * b[i]; i++ }
        return sum
    }

    fun l2Norm(v: FloatArray): Float {
        var sum = 0f
        for (x in v) sum += x * x
        return sqrt(sum)
    }

    /** Returns a new FloatArray with unit L2 norm; the input is untouched. */
    fun normalizeL2(v: FloatArray): FloatArray {
        val n = l2Norm(v)
        if (n < 1e-6f) return v
        return FloatArray(v.size) { v[it] / n }
    }

    /** Cosine similarity in [-1, 1]. Both vectors are normalised on the fly. */
    fun cosine(a: FloatArray, b: FloatArray): Float {
        val an = l2Norm(a)
        val bn = l2Norm(b)
        if (an < 1e-6f || bn < 1e-6f) return 0f
        return dot(a, b) / (an * bn)
    }

    /** Cosine of pre-normalised vectors (no L2 step); faster inner loop. */
    fun cosinePreNormalized(a: FloatArray, b: FloatArray): Float {
        return dot(a, b)
    }
}
