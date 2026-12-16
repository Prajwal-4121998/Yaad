package com.example.yaad.feature.meaning.domain

interface TextEmbedder {
    /**
     * Vectors are returned with length 1.
     */
    suspend fun embed(text: String, purpose: EmbedPurpose, title: String = ""): EmbedResult
}
