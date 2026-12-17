package com.example.yaad.core.common

fun interface MonotonicTimeSource {
    fun nanoTime(): Long
}
