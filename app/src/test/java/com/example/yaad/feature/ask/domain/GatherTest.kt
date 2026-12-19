package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.domain.ChunkSettings
import com.example.yaad.feature.search.domain.StoredChunk
import com.example.yaad.feature.search.domain.SearchNotes
import java.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatherTest {

    private val dispatcher = StandardTestDispatcher()

    @Test
    fun cosineAtLimitPassesBelowFails() = runTest(dispatcher) {
        val note1 = Note(1L, NoteKind.OTHER, "Note 1", "Content 1", null, null, emptyList(), null, Instant.now())
        val note2 = Note(2L, NoteKind.OTHER, "Note 2", "Content 2", null, null, emptyList(), null, Instant.now())

        val noteRepo = FakeNoteRepository(listOf(note1, note2))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "Content 1", vector = floatArrayOf(0.99f, 0.0f)),
            StoredChunk(id = 2L, noteId = 2L, text = "Content 2", vector = floatArrayOf(0.98f, 0.0f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.Ready(floatArrayOf(1.0f, 0.0f)))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))

        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)
        val rules = GroundingRules(minCosine = 0.99f, minWordHits = 10)

        val sources = gather("test query", searchNotes, noteRepo, rules)

        assertEquals(1, sources.size)
        assertEquals(1L, sources[0].note.id)
    }

    @Test
    fun twoWordHitsPassWithLowCosine() = runTest(dispatcher) {
        val note = Note(1L, NoteKind.OTHER, "Note 1", "apple banana orange", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "apple banana orange", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.Ready(floatArrayOf(1.0f, 0.0f)))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))

        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)
        val rules = GroundingRules(minCosine = 0.99f, minWordHits = 2)

        val sources = gather("apple banana", searchNotes, noteRepo, rules)

        assertEquals(1, sources.size)
        assertEquals(1L, sources[0].note.id)
    }

    @Test
    fun nullCosineAndOneWordHitFails() = runTest(dispatcher) {
        val note = Note(1L, NoteKind.OTHER, "Note 1", "apple orange", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "apple orange", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))

        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)
        val rules = GroundingRules(minCosine = 0.99f, minWordHits = 2)

        val sources = gather("apple", searchNotes, noteRepo, rules)

        assertTrue(sources.isEmpty())
    }

    @Test
    fun numberingFrom1AndDeletedNoteSkipped() = runTest(dispatcher) {
        val note2 = Note(2L, NoteKind.OTHER, "Note 2", "apple banana", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note2))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "apple banana", vector = floatArrayOf(0.1f, 0.9f)),
            StoredChunk(id = 2L, noteId = 2L, text = "apple banana", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))

        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)
        val rules = GroundingRules(minCosine = 0.99f, minWordHits = 2)

        val sources = gather("apple banana", searchNotes, noteRepo, rules)

        assertEquals(1, sources.size)
        assertEquals(1, sources[0].number)
        assertEquals(2L, sources[0].note.id)
    }
}
