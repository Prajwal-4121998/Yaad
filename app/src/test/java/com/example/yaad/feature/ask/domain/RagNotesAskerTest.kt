package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.domain.ChunkSettings
import com.example.yaad.feature.search.domain.StoredChunk
import com.example.yaad.feature.search.domain.SearchNotes
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RagNotesAskerTest {

    private val dispatcher = StandardTestDispatcher()

    class FakeAnswerer(var reply: ModelReply = ModelReply(true, "Answer", emptyList())) : NotesAnswerer {
        var called = false
        override suspend fun answer(question: String, sources: List<AskSource>): ModelReply {
            called = true
            return reply
        }
    }

    @Test
    fun noSourcesModelNotCalled() = runTest(dispatcher) {
        val noteRepo = FakeNoteRepository(emptyList())
        val chunkStore = FakeChunkStore(emptyList())
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))
        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)

        val answerer = FakeAnswerer()
        val asker = RagNotesAsker(searchNotes, noteRepo, answerer)

        val stages = mutableListOf<AskStage>()
        val result = asker.ask("test query") { stages.add(it) }

        assertEquals(NotesAnswer.NotInNotes(Reason.NoCloseNote), result.answer)
        assertEquals(0, result.sentCount)
        assertFalse(answerer.called)
        assertEquals(listOf(AskStage.Searching), stages)
    }

    @Test
    fun stageOrderAndModelCalledWhenSourcesExist() = runTest(dispatcher) {
        val note = Note(1L, NoteKind.OTHER, "Grocery", "Milk and bread", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "Milk and bread", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))
        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)

        val answerer = FakeAnswerer(ModelReply(true, "You bought milk", listOf(ModelCitation(1, "Milk"))))
        val asker = RagNotesAsker(searchNotes, noteRepo, answerer, GroundingRules(minWordHits = 1))

        val stages = mutableListOf<AskStage>()
        val result = asker.ask("Milk") { stages.add(it) }

        assertTrue(result.answer is NotesAnswer.Grounded)
        assertEquals(1, result.sentCount)
        assertTrue(answerer.called)
        assertEquals(listOf(AskStage.Searching, AskStage.Reading(1)), stages)
    }

    @Test
    fun cancellationExceptionIsNotSwallowed() = runTest(dispatcher) {
        val note = Note(1L, NoteKind.OTHER, "Grocery", "Milk and bread", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "Milk and bread", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))
        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)

        val answerer = object : NotesAnswerer {
            override suspend fun answer(question: String, sources: List<AskSource>): ModelReply {
                throw CancellationException("Cancelled")
            }
        }
        val asker = RagNotesAsker(searchNotes, noteRepo, answerer, GroundingRules(minWordHits = 1))

        try {
            asker.ask("Milk") {}
            org.junit.Assert.fail("Expected CancellationException")
        } catch (e: CancellationException) {
            assertEquals("Cancelled", e.message)
        }
    }

    @Test
    fun askExceptionPassesThrough() = runTest(dispatcher) {
        val note = Note(1L, NoteKind.OTHER, "Grocery", "Milk and bread", null, null, emptyList(), null, Instant.now())
        val noteRepo = FakeNoteRepository(listOf(note))
        val chunkStore = FakeChunkStore(listOf(
            StoredChunk(id = 1L, noteId = 1L, text = "Milk and bread", vector = floatArrayOf(0.1f, 0.9f))
        ))
        val embedder = FakeTextEmbedder(EmbedResult.ModelMissing("path", "file"))
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(600, 100))
        val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, dispatcher)

        val answerer = object : NotesAnswerer {
            override suspend fun answer(question: String, sources: List<AskSource>): ModelReply {
                throw AskException(retryable = false, message = "Custom Ask Exception")
            }
        }
        val asker = RagNotesAsker(searchNotes, noteRepo, answerer, GroundingRules(minWordHits = 1))

        try {
            asker.ask("Milk") {}
            org.junit.Assert.fail("Expected AskException")
        } catch (e: AskException) {
            assertFalse(e.retryable)
            assertEquals("Custom Ask Exception", e.message)
        }
    }
}
