package com.example.yaad.feature.notes.data

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import java.time.Instant
import java.time.LocalDate

fun Note.toEntity(): NoteEntity {
    return NoteEntity(
        id = id,
        kind = kind.name,
        title = title,
        text = text,
        date = date?.toString(),
        amount = amount,
        todos = todos.joinToString("\n"),
        photoPath = photoPath,
        createdAt = createdAt.toEpochMilli()
    )
}

fun NoteEntity.toNote(): Note {
    val safeKind = runCatching { NoteKind.valueOf(kind) }.getOrDefault(NoteKind.OTHER)
    val safeDate = if (date.isNullOrBlank()) {
        null
    } else {
        runCatching { LocalDate.parse(date) }.getOrNull()
    }
    val safeTodos = if (todos.isEmpty()) emptyList() else todos.split("\n")

    return Note(
        id = id,
        kind = safeKind,
        title = title,
        text = text,
        date = safeDate,
        amount = amount,
        todos = safeTodos,
        photoPath = photoPath,
        createdAt = Instant.ofEpochMilli(createdAt)
    )
}
