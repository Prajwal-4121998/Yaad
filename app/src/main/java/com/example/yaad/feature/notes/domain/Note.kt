package com.example.yaad.feature.notes.domain

import java.time.Instant
import java.time.LocalDate

data class Note(
    val id: Long = 0,
    val kind: NoteKind,
    val title: String,
    val text: String,
    val date: LocalDate?,
    val amount: Double?,
    val todos: List<String>,
    val photoPath: String?,
    val createdAt: Instant
)
