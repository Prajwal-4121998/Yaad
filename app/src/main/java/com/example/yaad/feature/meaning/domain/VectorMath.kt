package com.example.yaad.feature.meaning.domain

import kotlin.math.sqrt

object VectorMath {
    fun dot(a: FloatArray, b: FloatArray): Float {
        require(a.size == b.size) { "Vectors from different models: ${a.size} and ${b.size}" }
        var sum = 0f
        for (i in a.indices) {
            sum += a[i] * b[i]
        }
        return sum
    }

    fun normalize(v: FloatArray): FloatArray {
        val mag = sqrt(dot(v, v).toDouble()).toFloat()
        if (mag == 0f) {
            return v
        }
        val normalized = FloatArray(v.size)
        for (i in v.indices) {
            normalized[i] = v[i] / mag
        }
        return normalized
    }

    fun cosine(a: FloatArray, b: FloatArray): Float {
        return dot(normalize(a), normalize(b))
    }
}
