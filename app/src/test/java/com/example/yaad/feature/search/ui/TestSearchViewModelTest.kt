package com.example.yaad.feature.search.ui

import app.cash.turbine.test
import com.example.yaad.core.common.MonotonicTimeSource
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.domain.ChunkStore
import com.example.yaad.feature.search.domain.EvaluateSearch
import com.example.yaad.feature.search.domain.FakeChunkSettingsSource
import com.example.yaad.feature.search.domain.IndexRequester
import com.example.yaad.feature.search.domain.NewChunk
import com.example.yaad.feature.search.domain.Probe
import com.example.yaad.feature.search.domain.ProbeStore
import com.example.yaad.feature.search.domain.SearchNotes
import com.example.yaad.feature.search.domain.StoredChunk
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class FakeProbeStore : ProbeStore {
    var probes = mutableListOf<Probe>()
    override suspend fun load(): List<Probe> = probes
    override suspend fun save(probes: List<Probe>) {
        this.probes = probes.toMutableList()
    }
}

class FakeIndexRequester : IndexRequester {
    var requested = false
    override fun requestIndex() {
        requested = true
    }
}

class TrackingFakeChunkStore : ChunkStore {
    private val store = mutableMapOf<String, MutableMap<Long, List<NewChunk>>>()
    var countsReadCount = 0

    override suspend fun replace(noteId: Long, indexKey: String, chunks: List<NewChunk>) {
        store.getOrPut(indexKey) { mutableMapOf() }[noteId] = chunks
    }

    override suspend fun deleteOtherIndexes(indexKey: String) {
        val keysToRemove = store.keys.filter { it != indexKey }
        keysToRemove.forEach { store.remove(it) }
    }

    override suspend fun deleteNotesNotIn(ids: List<Long>) {
        val idSet = ids.toSet()
        for (map in store.values) {
            val keysToRemove = map.keys.filter { it !in idSet }
            keysToRemove.forEach { map.remove(it) }
        }
    }

    override suspend fun indexedNoteIds(indexKey: String): Set<Long> {
        return store[indexKey]?.keys ?: emptySet()
    }

    override suspend fun all(indexKey: String): List<StoredChunk> {
        val map = store[indexKey] ?: return emptyList()
        val result = mutableListOf<StoredChunk>()
        var idCounter = 1L
        for ((noteId, chunks) in map) {
            for (chunk in chunks) {
                result.add(StoredChunk(id = idCounter++, noteId = noteId, text = chunk.text, vector = chunk.vector))
            }
        }
        return result
    }

    override suspend fun counts(indexKey: String): Int {
        countsReadCount++
        return store[indexKey]?.values?.sumOf { it.size } ?: 0
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TestSearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun sampleNote(id: Long, title: String) = Note(
        id = id,
        kind = NoteKind.OTHER,
        title = title,
        text = "text",
        date = null,
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    @Test
    fun addAndRemoveProbe_savesToStore() = runTest {
        val probeStore = FakeProbeStore()
        val chunkReader = com.example.yaad.feature.search.domain.FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexRequester = FakeIndexRequester()
        val timeSource = MonotonicTimeSource { 0L }
        val evaluateSearch = EvaluateSearch(timeSource)
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val repo = FakeNoteRepository()
        repo.notesFlow.value = listOf(sampleNote(1L, "Note 1"))
        val searchNotes = SearchNotes(embedder, chunkReader, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val indexStatus = FakeIndexStatus()

        val viewModel = TestSearchViewModel(
            probeStore, chunkReader, settingsSource, indexRequester,
            evaluateSearch, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            viewModel.onEvent(TestSearchEvent.QuestionChanged("Q1"))
            viewModel.onEvent(TestSearchEvent.NotePicked(1L))
            viewModel.onEvent(TestSearchEvent.AddProbe)

            var state = awaitItem()
            while (state.probes.isEmpty()) {
                state = awaitItem()
            }
            assertEquals(1, state.probes.size)
            assertEquals("Q1", state.probes[0].probe.question)
            assertEquals(1, probeStore.probes.size)

            viewModel.onEvent(TestSearchEvent.RemoveProbe(state.probes[0].probe))
            var state2 = awaitItem()
            while (state2.probes.isNotEmpty()) {
                state2 = awaitItem()
            }
            assertEquals(0, state2.probes.size)
            assertEquals(0, probeStore.probes.size)
        }
    }

    @Test
    fun chunkSizeSelectedAndRebuild_callsUpdateAndRequestIndex() = runTest {
        val probeStore = FakeProbeStore()
        val chunkReader = com.example.yaad.feature.search.domain.FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexRequester = FakeIndexRequester()
        val timeSource = MonotonicTimeSource { 0L }
        val evaluateSearch = EvaluateSearch(timeSource)
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val repo = FakeNoteRepository()
        val searchNotes = SearchNotes(embedder, chunkReader, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val indexStatus = FakeIndexStatus()

        val viewModel = TestSearchViewModel(
            probeStore, chunkReader, settingsSource, indexRequester,
            evaluateSearch, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            awaitItem()

            viewModel.onEvent(TestSearchEvent.ChunkSizeSelected(1500))
            var state = awaitItem()
            while (state.selectedChunkSize != 1500) {
                state = awaitItem()
            }

            viewModel.onEvent(TestSearchEvent.Rebuild)

            assertEquals(1500, settingsSource.current().maxChars)
            assertTrue(indexRequester.requested)
        }
    }

    @Test
    fun probeWithDeletedNote_isSkipped() = runTest {
        val probeStore = FakeProbeStore().apply {
            probes.add(Probe("Q1", 999L))
        }
        val chunkReader = com.example.yaad.feature.search.domain.FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexRequester = FakeIndexRequester()
        val timeSource = MonotonicTimeSource { 0L }
        val evaluateSearch = EvaluateSearch(timeSource)
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val repo = FakeNoteRepository()
        repo.notesFlow.value = listOf(sampleNote(1L, "Note 1"))
        val searchNotes = SearchNotes(embedder, chunkReader, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val indexStatus = FakeIndexStatus()

        val viewModel = TestSearchViewModel(
            probeStore, chunkReader, settingsSource, indexRequester,
            evaluateSearch, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.skippedCount == 0 && state.probes.isEmpty()) {
                state = awaitItem()
            }
            assertEquals(0, state.probes.size)
            assertEquals(1, state.skippedCount)
        }
    }

    @Test
    fun countsReadAgain_whenIsIndexingGoesTrueToFalse() = runTest {
        val probeStore = FakeProbeStore()
        val chunkReader = TrackingFakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexRequester = FakeIndexRequester()
        val timeSource = MonotonicTimeSource { 0L }
        val evaluateSearch = EvaluateSearch(timeSource)
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val repo = FakeNoteRepository()
        val searchNotes = SearchNotes(embedder, chunkReader, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val indexStatus = FakeIndexStatus(MutableStateFlow(false))

        val viewModel = TestSearchViewModel(
            probeStore, chunkReader, settingsSource, indexRequester,
            evaluateSearch, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher
        )

        backgroundScope.launch(mainDispatcherRule.testDispatcher) {
            viewModel.uiState.collect {}
        }

        advanceUntilIdle()
        val initialCountsRead = chunkReader.countsReadCount

        val settingsKey = settingsSource.current().key
        chunkReader.replace(1L, settingsKey, listOf(NewChunk("chunk", floatArrayOf(1f))))

        indexStatus.isIndexing.value = true
        advanceUntilIdle()

        indexStatus.isIndexing.value = false
        advanceUntilIdle()

        assertTrue(chunkReader.countsReadCount > initialCountsRead)
        assertEquals(1, viewModel.uiState.value.indexStats.chunksCount)
    }

    @Test
    fun countsReadAgain_afterRebuild() = runTest {
        val probeStore = FakeProbeStore()
        val chunkReader = com.example.yaad.feature.search.domain.FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val indexRequester = FakeIndexRequester()
        val timeSource = MonotonicTimeSource { 0L }
        val evaluateSearch = EvaluateSearch(timeSource)
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val repo = FakeNoteRepository()
        val searchNotes = SearchNotes(embedder, chunkReader, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val indexStatus = FakeIndexStatus()

        val viewModel = TestSearchViewModel(
            probeStore, chunkReader, settingsSource, indexRequester,
            evaluateSearch, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            val state0 = awaitItem()
            assertEquals(0, state0.indexStats.chunksCount)

            val settingsKey = settingsSource.current().key
            chunkReader.replace(1L, settingsKey, listOf(NewChunk("chunk after rebuild", floatArrayOf(1f))))

            viewModel.onEvent(TestSearchEvent.Rebuild)

            var state = awaitItem()
            while (state.indexStats.chunksCount == 0) {
                state = awaitItem()
            }
            assertEquals(1, state.indexStats.chunksCount)
            assertTrue(indexRequester.requested)
        }
    }
}
