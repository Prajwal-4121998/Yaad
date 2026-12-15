package com.example.yaad.feature.snap.data

import kotlin.math.roundToInt

fun fitWithin(width: Int, height: Int, maxSide: Int): Pair<Int, Int> {
    if (width <= maxSide && height <= maxSide) {
        return Pair(width, height)
    }
    val longerSide = maxOf(width, height)
    val scale = maxSide.toDouble() / longerSide.toDouble()
    val scaledWidth = (width * scale).roundToInt().coerceAtLeast(1)
    val scaledHeight = (height * scale).roundToInt().coerceAtLeast(1)
    return Pair(scaledWidth, scaledHeight)
}
