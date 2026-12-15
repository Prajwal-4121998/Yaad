package com.example.yaad.feature.notes.data

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class NoteRepositoryImplTest {

    private class FakeNoteDao : NoteDao {
        val savedEntities = mutableListOf<NoteEntity>()
        private val flow = MutableStateFlow<List<NoteEntity>>(emptyList())
        private var autoId = 1L

        override fun observeAll(): Flow<List<NoteEntity>> = flow

        override suspend fun insert(entity: NoteEntity): Long {
            val idToUse = if (entity.id == 0L) autoId++ else entity.id
            val inserted = entity.copy(id = idToUse)
            savedEntities.add(inserted)
            flow.value = savedEntities.toList()
            return idToUse
        }
    }

    private val sampleNote = Note(
        id = 0L,
        kind = NoteKind.BILL,
        title = "Test Note",
        text = "Test Content",
        date = LocalDate.of(2025, 1, 1),
        amount = 50.0,
        todos = listOf("todo1"),
        photoPath = null,
        createdAt = Instant.ofEpochMilli(1000L)
    )

    @Test
    fun save_mapsNoteToEntityAndReturnsId() = runTest {
        val dao = FakeNoteDao()
        val repository = NoteRepositoryImpl(dao)

        val generatedId = repository.save(sampleNote)

        assertEquals(1L, generatedId)
        assertEquals(1, dao.savedEntities.size)
        val entity = dao.savedEntities.first()
        assertEquals("BILL", entity.kind)
        assertEquals("Test Note", entity.title)
        assertEquals("Test Content", entity.text)
        assertEquals("2025-01-01", entity.date)
        assertEquals(50.0, entity.amount!!, 0.001)
        assertEquals("todo1", entity.todos)
        assertEquals(1000L, entity.createdAt)
    }

    @Test
    fun observeNotes_mapsEntitiesToNotes() = runTest {
        val dao = FakeNoteDao()
        val repository = NoteRepositoryImpl(dao)

        repository.save(sampleNote)

        val notes = repository.observeNotes().first()
        assertEquals(1, notes.size)
        val note = notes.first()
        assertEquals(1L, note.id)
        assertEquals(NoteKind.BILL, note.kind)
        assertEquals("Test Note", note.title)
    }

    @Test
    fun observeNotes_emptyDao_emitsEmptyList() = runTest {
        val dao = FakeNoteDao()
        val repository = NoteRepositoryImpl(dao)

        val notes = repository.observeNotes().first()
        assertTrue(notes.isEmpty())
    }
}
