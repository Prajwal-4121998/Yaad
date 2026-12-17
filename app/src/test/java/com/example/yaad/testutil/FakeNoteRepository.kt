package com.example.yaad.testutil

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class FakeNoteRepository : NoteRepository {
    val notesFlow = MutableStateFlow<List<Note>>(emptyList())
    val savedNotes = mutableListOf<Note>()
    var exceptionOnSave: Throwable? = null
    var errorToEmit: Throwable? = null

    override fun observeNotes(): Flow<List<Note>> = flow {
        errorToEmit?.let { throw it }
        emitAll(notesFlow)
    }

    override suspend fun save(note: Note): Long {
        exceptionOnSave?.let { throw it }
        savedNotes.add(note)
        val newNotes = notesFlow.value + note
        notesFlow.value = newNotes
        return newNotes.size.toLong()
    }

    override suspend fun getNotes(): List<Note> {
        return notesFlow.value
    }
}
