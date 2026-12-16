package com.example.yaad.feature.meaning.domain

import com.example.yaad.feature.notes.domain.Note

data class SimilarNote(
    val note: Note,
    val score: Float
)

sealed interface SimilarNotesResult {
    data class Found(val notes: List<SimilarNote>) : SimilarNotesResult
    data class ModelMissing(val folderPath: String, val fileName: String) : SimilarNotesResult
    data object Failed : SimilarNotesResult
}
