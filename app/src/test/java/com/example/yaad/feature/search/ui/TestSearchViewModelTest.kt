package com.example.yaad.feature.search.ui

import app.cash.turbine.test
import com.example.yaad.core.common.MonotonicTimeSource
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.domain.EvaluateSearch
import com.example.yaad.feature.search.domain.FakeChunkSettingsSource
import com.example.yaad.feature.search.domain.FakeChunkStore
import com.example.yaad.feature.search.domain.IndexRequester
import com.example.yaad.feature.search.domain.Probe
import com.example.yaad.feature.search.domain.ProbeStore
import com.example.yaad.feature.search.domain.SearchNotes
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
        val chunkReader = FakeChunkStore()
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
        val chunkReader = FakeChunkStore()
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
        val chunkReader = FakeChunkStore()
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
}
