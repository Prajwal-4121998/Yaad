package com.example.yaad.feature.search.data

import java.nio.ByteBuffer
import java.nio.ByteOrder

object VectorCodec {
    fun FloatArray.toBytes(): ByteArray {
        if (isEmpty()) return ByteArray(0)
        val buffer = ByteBuffer.allocate(size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (f in this) {
            buffer.putFloat(f)
        }
        return buffer.array()
    }

    fun ByteArray.toFloats(): FloatArray {
        if (isEmpty()) return FloatArray(0)
        require(size % 4 == 0) { "ByteArray size must be a multiple of 4" }
        val buffer = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
        val result = FloatArray(size / 4)
        for (i in result.indices) {
            result[i] = buffer.getFloat()
        }
        return result
    }
}
