package com.example.yaad.feature.snap.domain

interface SizeBenchmark {
    suspend fun compare(photoUri: String): List<SizeResult>
}
