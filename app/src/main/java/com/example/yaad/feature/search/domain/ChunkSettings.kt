package com.example.yaad.feature.search.domain

data class ChunkSettings(
    val maxChars: Int = 600,
    val overlap: Int = 100
) {
    val key: String get() = "c${maxChars}o${overlap}"
}
