package com.example.yaad.feature.meaning.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class VectorMathTest {

    @Test
    fun dot_validVectors_returnsProductSum() {
        val a = floatArrayOf(1f, 2f, 3f)
        val b = floatArrayOf(4f, 5f, 6f)
        val result = VectorMath.dot(a, b)
        assertEquals(32f, result, 1e-5f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun dot_differentSize_throwsExceptionWithSpecificMessage() {
        val a = floatArrayOf(1f, 2f)
        val b = floatArrayOf(1f, 2f, 3f)
        try {
            VectorMath.dot(a, b)
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Vectors from different models: 2 and 3") == true)
            throw e
        }
    }

    @Test
    fun normalize_nonZeroVector_returnsUnitLength() {
        val v = floatArrayOf(3f, 4f)
        val normalized = VectorMath.normalize(v)
        val dotSelf = VectorMath.dot(normalized, normalized)
        assertEquals(1f, dotSelf, 1e-5f)
    }

    @Test
    fun normalize_zeroVector_returnsOriginal() {
        val v = floatArrayOf(0f, 0f, 0f)
        val normalized = VectorMath.normalize(v)
        assertArrayEquals(v, normalized, 1e-5f)
    }

    @Test
    fun cosine_validVectors_returnsCorrectCosine() {
        val a = floatArrayOf(1f, 0f)
        val b = floatArrayOf(1f, 1f)
        val cos = VectorMath.cosine(a, b)
        val expected = 1f / sqrt(2f)
        assertEquals(expected, cos, 1e-5f)
    }
}
