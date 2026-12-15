package com.example.yaad.feature.snap.domain

import com.example.yaad.feature.notes.domain.NoteKind
import java.time.LocalDate

fun RawPhotoReading.toPhotoResult(photoPath: String?): PhotoResult {
    if (!readable || text.isBlank()) {
        return PhotoResult.Unreadable
    }

    val parsedDate = date?.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }

    val parsedAmount = amount?.takeIf { it.isFinite() && it > 0.0 }

    val finalTitle = if (title.isBlank()) "Untitled" else title.trim()
    val noteKind = NoteKind.fromWire(kind)

    val cleanedTodos = todos.map { it.trim() }.filter { it.isNotBlank() }
    val cleanedUnsure = unsure.map { it.trim() }.filter { it.isNotBlank() }

    val draft = NoteDraft(
        kind = noteKind,
        title = finalTitle,
        text = text,
        date = parsedDate,
        amount = parsedAmount,
        todos = cleanedTodos,
        photoPath = photoPath
    )

    return PhotoResult.Read(draft = draft, unsure = cleanedUnsure)
}
