package com.example.yaad.feature.snap.data

import android.graphics.Bitmap

data class ModelReply(
    val text: String,
    val imageTokens: Int?
)

interface PhotoModel {
    suspend fun generate(photo: Bitmap, userText: String): ModelReply
}
