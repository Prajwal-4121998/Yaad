package com.example.yaad.feature.ask.domain

data class GroundingRules(
    val minCosine: Float = AskDefaults.MIN_COSINE,
    val minWordHits: Int = AskDefaults.MIN_WORD_HITS
)
