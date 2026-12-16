package com.example.yaad.feature.meaning.domain

import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.FakeTextEmbedder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.math.sqrt

class FindSimilarNotesTest {

    private val targetNote = Note(
        id = 1L,
        kind = NoteKind.OTHER,
        title = "Grocery",
        text = "Buy milk and eggs",
        date = null,
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    @Test
    fun findSimilarNotes_excludesSelf_top3_sorted_limitFilter() = runTest {
        val noteSameId = targetNote.copy(text = "Self note")
        val noteHigh = Note(id = 2L, kind = NoteKind.OTHER, title = "Store", text = "Milk", date = null, amount = null, todos = emptyList(), photoPath = null, createdAt = Instant.now())
        val noteHighest = Note(id = 3L, kind = NoteKind.OTHER, title = "Supermarket", text = "Eggs", date = null, amount = null, todos = emptyList(), photoPath = null, createdAt = Instant.now())
        val noteMedium = Note(id = 4L, kind = NoteKind.OTHER, title = "Food", text = "Bread", date = null, amount = null, todos = emptyList(), photoPath = null, createdAt = Instant.now())
        val noteLow = Note(id = 5L, kind = NoteKind.OTHER, title = "Other", text = "Random", date = null, amount = null, todos = emptyList(), photoPath = null, createdAt = Instant.now())
        val noteBelowLimit = Note(id = 6L, kind = NoteKind.OTHER, title = "Unrelated", text = "Car", date = null, amount = null, todos = emptyList(), photoPath = null, createdAt = Instant.now())

        val all = listOf(targetNote, noteSameId, noteHigh, noteHighest, noteMedium, noteLow, noteBelowLimit)

        val embedder = FakeTextEmbedder { text, _, _ ->
            val score = when {
                text.contains("Buy milk and eggs") -> 1f
                text.contains("Eggs") -> 0.95f
                text.contains("Milk") -> 0.90f
                text.contains("Bread") -> SIMILARITY_LIMIT + 0.05f
                text.contains("Random") -> SIMILARITY_LIMIT - 0.10f
                text.contains("Car") -> 0.10f
                else -> 1f
            }
            val vec = floatArrayOf(score, sqrt(1f - score * score))
            EmbedResult.Ready(VectorMath.normalize(vec))
        }

        val findSimilarNotes = FindSimilarNotes(embedder)
        val result = findSimilarNotes(targetNote, all)

        assertTrue(result is SimilarNotesResult.Found)
        val foundNotes = (result as SimilarNotesResult.Found).notes

        assertEquals(3, foundNotes.size)
        assertEquals(3L, foundNotes[0].note.id)
        assertEquals(2L, foundNotes[1].note.id)
        assertEquals(4L, foundNotes[2].note.id)
        assertTrue(foundNotes[0].score >= foundNotes[1].score)
        assertTrue(foundNotes[1].score >= foundNotes[2].score)
    }

    @Test
    fun findSimilarNotes_modelMissing_passesThrough() = runTest {
        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("dir", "mod.tflite")
        }
        val findSimilarNotes = FindSimilarNotes(embedder)
        val result = findSimilarNotes(targetNote, listOf(targetNote))
        assertEquals(SimilarNotesResult.ModelMissing("dir", "mod.tflite"), result)
    }

    @Test
    fun findSimilarNotes_failed_passesThrough() = runTest {
        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.Failed
        }
        val findSimilarNotes = FindSimilarNotes(embedder)
        val result = findSimilarNotes(targetNote, listOf(targetNote))
        assertEquals(SimilarNotesResult.Failed, result)
    }
}
