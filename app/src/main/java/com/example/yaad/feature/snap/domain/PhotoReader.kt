package com.example.yaad.feature.snap.domain

interface PhotoReader {
    suspend fun read(photoUri: String): PhotoResult
}
