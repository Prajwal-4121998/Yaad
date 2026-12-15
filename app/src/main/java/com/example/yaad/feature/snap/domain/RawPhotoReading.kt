package com.example.yaad.feature.snap.domain

data class RawPhotoReading(
    val readable: Boolean,
    val kind: String,
    val title: String,
    val text: String,
    val date: String?,
    val amount: Double?,
    val todos: List<String>,
    val unsure: List<String>
)
