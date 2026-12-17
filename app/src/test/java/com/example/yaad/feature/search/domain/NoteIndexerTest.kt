package com.example.yaad.feature.search.domain

import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NoteIndexerTest {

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
    fun noteIndexer_modelMissing_storesNothing() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Title", "Text")
        repo.notesFlow.value = listOf(note)

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("folder", "model.tflite")
        }
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexer = NoteIndexer(embedder, store, repo, settingsSource, dispatcher)

        val result = indexer.catchUp()
        assertTrue(result.modelMissing)
        assertEquals(0, store.all(settingsSource.current().key).size)
    }

    @Test
    fun noteIndexer_reAdd_replaces() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Title", "Text")
        repo.notesFlow.value = listOf(note)

        val embedder = FakeTextEmbedder()
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexer = NoteIndexer(embedder, store, repo, settingsSource, dispatcher)

        indexer.add(note)
        val firstCount = store.all(settingsSource.current().key).size

        indexer.add(note)
        val secondCount = store.all(settingsSource.current().key).size
        assertEquals(firstCount, secondCount)
    }

    @Test
    fun noteIndexer_catchUpTwice_isSame() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Title", "Text")
        repo.notesFlow.value = listOf(note)

        val embedder = FakeTextEmbedder()
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexer = NoteIndexer(embedder, store, repo, settingsSource, dispatcher)

        val res1 = indexer.catchUp()
        val res2 = indexer.catchUp()
        assertEquals(1, res1.indexed)
        assertEquals(0, res2.indexed)
    }

    @Test
    fun noteIndexer_changedSettings_reindexes() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Title", "Text")
        repo.notesFlow.value = listOf(note)

        val embedder = FakeTextEmbedder()
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource(ChunkSettings(maxChars = 600))

        val indexer = NoteIndexer(embedder, store, repo, settingsSource, dispatcher)
        indexer.catchUp()
        assertEquals(1, store.all(ChunkSettings(maxChars = 600).key).size)

        settingsSource.update(ChunkSettings(maxChars = 300))
        indexer.catchUp()
        assertEquals(0, store.all(ChunkSettings(maxChars = 600).key).size)
        assertEquals(1, store.all(ChunkSettings(maxChars = 300).key).size)
    }

    @Test
    fun noteIndexer_deletedNote_chunksRemoved() = runTest(dispatcher) {
        val repo = FakeNoteRepository()
        val note = sampleNote(1L, "Title", "Text")
        repo.notesFlow.value = listOf(note)

        val embedder = FakeTextEmbedder()
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexer = NoteIndexer(embedder, store, repo, settingsSource, dispatcher)

        indexer.catchUp()
        assertEquals(1, store.all(settingsSource.current().key).size)

        repo.notesFlow.value = emptyList()
        indexer.catchUp()
        assertEquals(0, store.all(settingsSource.current().key).size)
    }
}
