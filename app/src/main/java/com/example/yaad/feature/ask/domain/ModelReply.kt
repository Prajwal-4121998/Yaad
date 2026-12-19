package com.example.yaad.feature.ask.domain

data class ModelCitation(
    val sourceNumber: Int,
    val quote: String
)

data class ModelReply(
    val found: Boolean,
    val answer: String,
    val citations: List<ModelCitation>
)
