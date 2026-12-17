package com.example.yaad.feature.notes.domain

import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun save(note: Note): Long
    suspend fun getNotes(): List<Note>
}
