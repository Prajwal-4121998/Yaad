package com.example.yaad.feature.search.data

import com.example.yaad.feature.search.data.VectorCodec.toBytes
import com.example.yaad.feature.search.data.VectorCodec.toFloats
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class VectorCodecTest {

    @Test
    fun vectorCodec_roundTrip() {
        val original = floatArrayOf(1.0f, -2.5f, 0.0f, 3.14159f)
        val bytes = original.toBytes()
        val restored = bytes.toFloats()
        assertArrayEquals(original, restored, 0.00001f)
    }

    @Test
    fun vectorCodec_size() {
        val original = floatArrayOf(0.5f, 1.5f, 2.5f)
        val bytes = original.toBytes()
        assertEquals(12, bytes.size)
    }

    @Test
    fun vectorCodec_emptyArray() {
        val emptyFloats = floatArrayOf()
        val bytes = emptyFloats.toBytes()
        assertEquals(0, bytes.size)
        val restored = bytes.toFloats()
        assertEquals(0, restored.size)
    }
}
