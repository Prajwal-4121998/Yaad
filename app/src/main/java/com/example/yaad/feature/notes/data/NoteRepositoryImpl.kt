package com.example.yaad.feature.notes.data

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class NoteRepositoryImpl @Inject constructor(
    private val dao: NoteDao
) : NoteRepository {

    override fun observeNotes(): Flow<List<Note>> {
        return dao.observeAll().map { entities ->
            entities.map { it.toNote() }
        }
    }

    override suspend fun save(note: Note): Long {
        return dao.insert(note.toEntity())
    }

    override suspend fun getNotes(): List<Note> {
        return observeNotes().first()
    }
}
