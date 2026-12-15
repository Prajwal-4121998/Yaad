package com.example.yaad.feature.snap.domain

sealed interface PhotoResult {
    data class Read(val draft: NoteDraft, val unsure: List<String>) : PhotoResult
    data object Unreadable : PhotoResult
}
