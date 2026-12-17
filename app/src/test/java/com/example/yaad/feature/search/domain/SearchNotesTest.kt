package com.example.yaad.feature.search.domain

import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.VectorMath
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SearchNotesTest {

    private val dispatcher = StandardTestDispatcher()

    private fun sampleNote(id: Long, title: String, text: String) = Note(
        id = id,
        kind = NoteKind.OTHER,
        title = title,
        text = text,
        date = null,
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    @Test
    fun searchNotes_oneHitPerNote() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Grocery", "Buy milk and bread")
        repo.notesFlow.value = listOf(note)

        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("Buy milk and bread", floatArrayOf(1f, 0f, 0f))))

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.Ready(VectorMath.normalize(floatArrayOf(1f, 0f, 0f)))
        }
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, dispatcher)

        val result = searchNotes.search("milk")
        assertEquals(1, result.hits.size)
        assertEquals(1L, result.hits[0].noteId)
    }

    @Test
    fun searchNotes_wholeWordOnly() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Category", "This is a category of items")
        repo.notesFlow.value = listOf(note)

        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("This is a category of items", floatArrayOf(1f, 0f, 0f))))

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("f", "m")
        }
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, dispatcher)

        val hits = searchNotes.byWords("cat")
        assertEquals(0, hits.size)

        val hits2 = searchNotes.byWords("category")
        assertEquals(1, hits2.size)
    }

    @Test
    fun searchNotes_noteInBothListsRanksFirst() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note1 = sampleNote(1L, "Python", "Python programming")
        val note2 = sampleNote(2L, "Kotlin", "Kotlin development")
        repo.notesFlow.value = listOf(note1, note2)

        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("Python programming", floatArrayOf(1f, 0f, 0f))))
        store.replace(2L, settingsSource.current().key, listOf(NewChunk("Kotlin development", floatArrayOf(0f, 1f, 0f))))

        val embedder = FakeTextEmbedder { text, _, _ ->
            val v = if (text.contains("Python")) floatArrayOf(1f, 0f, 0f) else floatArrayOf(0f, 1f, 0f)
            EmbedResult.Ready(VectorMath.normalize(v))
        }
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, dispatcher)

        val result = searchNotes.search("Python")
        assertTrue(result.hits.isNotEmpty())
        assertEquals(1L, result.hits[0].noteId)
    }

    @Test
    fun searchNotes_modelMissingFallback() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Meeting", "Discussion on project")
        repo.notesFlow.value = listOf(note)

        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("Discussion on project", floatArrayOf(1f, 0f, 0f))))

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("f", "m")
        }
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, dispatcher)

        val result = searchNotes.search("project")
        assertFalse(result.meaningAvailable)
        assertEquals(1, result.hits.size)
    }

    @Test
    fun searchNotes_deletedNoteDropped() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Task", "Do laundry")
        repo.notesFlow.value = listOf(note)

        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("Do laundry", floatArrayOf(1f, 0f, 0f))))

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.Ready(VectorMath.normalize(floatArrayOf(1f, 0f, 0f)))
        }
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, dispatcher)

        repo.notesFlow.value = emptyList()

        val result = searchNotes.search("laundry")
        assertEquals(0, result.hits.size)
    }
}
