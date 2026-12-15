package com.example.yaad.feature.snap.domain

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import java.time.Instant
import java.time.LocalDate

data class NoteDraft(
    val kind: NoteKind,
    val title: String,
    val text: String,
    val date: LocalDate?,
    val amount: Double?,
    val todos: List<String>,
    val photoPath: String?
)

fun NoteDraft.toNote(createdAt: Instant): Note {
    return Note(
        kind = kind,
        title = title,
        text = text,
        date = date,
        amount = amount,
        todos = todos,
        photoPath = photoPath,
        createdAt = createdAt
    )
}
