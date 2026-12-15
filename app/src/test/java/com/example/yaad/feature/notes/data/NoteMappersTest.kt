package com.example.yaad.feature.notes.data

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class NoteMappersTest {

    private val sampleNote = Note(
        id = 1L,
        kind = NoteKind.BILL,
        title = "Electricity Bill",
        text = "Pay by end of month",
        date = LocalDate.of(2025, 3, 10),
        amount = 123.45,
        todos = listOf("Pay bill", "Check usage"),
        photoPath = "/path/to/photo.jpg",
        createdAt = Instant.ofEpochMilli(1700000000000L)
    )

    private val sampleEntity = NoteEntity(
        id = 1L,
        kind = "BILL",
        title = "Electricity Bill",
        text = "Pay by end of month",
        date = "2025-03-10",
        amount = 123.45,
        todos = "Pay bill\nCheck usage",
        photoPath = "/path/to/photo.jpg",
        createdAt = 1700000000000L
    )

    @Test
    fun toEntity_storesKindAsName() {
        val entity = sampleNote.copy(kind = NoteKind.INVITE).toEntity()
        assertEquals("INVITE", entity.kind)
    }

    @Test
    fun toEntity_storesDateAsIsoString() {
        val entity = sampleNote.copy(date = LocalDate.of(2025, 3, 10)).toEntity()
        assertEquals("2025-03-10", entity.date)
    }

    @Test
    fun toEntity_nullDate_staysNull() {
        val entity = sampleNote.copy(date = null).toEntity()
        assertNull(entity.date)
    }

    @Test
    fun toEntity_joinsTodosWithNewline() {
        val entity = sampleNote.copy(todos = listOf("item1", "item2")).toEntity()
        assertEquals("item1\nitem2", entity.todos)
    }

    @Test
    fun toNote_splitsTodos() {
        val note = sampleEntity.copy(todos = "item1\nitem2").toNote()
        assertEquals(listOf("item1", "item2"), note.todos)
    }

    @Test
    fun toNote_emptyTodos_givesEmptyList() {
        val note = sampleEntity.copy(todos = "").toNote()
        assertEquals(emptyList<String>(), note.todos)
    }

    @Test
    fun toNote_unknownKind_becomesOther() {
        val note = sampleEntity.copy(kind = "INVALID_KIND").toNote()
        assertEquals(NoteKind.OTHER, note.kind)
    }

    @Test
    fun toNote_badDate_becomesNull() {
        val note = sampleEntity.copy(date = "bad-date-format").toNote()
        assertNull(note.date)
    }

    @Test
    fun roundTrip_keepsAllFields() {
        val entity = sampleNote.toEntity()
        val restoredNote = entity.toNote()
        assertEquals(sampleNote, restoredNote)
    }
}
