package com.example.yaad.feature.search.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.domain.IndexStatus
import com.example.yaad.feature.search.domain.NewChunk
import com.example.yaad.feature.search.domain.SearchNotes
import com.example.yaad.feature.search.domain.FakeChunkSettingsSource
import com.example.yaad.feature.search.domain.FakeChunkStore
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class FakeIndexStatus(override val isIndexing: MutableStateFlow<Boolean> = MutableStateFlow(false)) : IndexStatus

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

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
    fun blankQuery_isIdle() = runTest {
        val repo = FakeNoteRepository()
        val indexStatus = FakeIndexStatus()
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val savedStateHandle = SavedStateHandle()

        val viewModel = SearchViewModel(savedStateHandle, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(SearchBody.Idle, state.body)
        }
    }

    @Test
    fun queryChanged_debouncesAndSearches() = runTest {
        val repo = FakeNoteRepository()
        repo.notesFlow.value = listOf(sampleNote(1L, "Note 1"))
        val indexStatus = FakeIndexStatus()
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        store.replace(1L, settingsSource.current().key, listOf(NewChunk("text", floatArrayOf(1f))))
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val savedStateHandle = SavedStateHandle()

        val viewModel = SearchViewModel(savedStateHandle, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(SearchBody.Idle, awaitItem().body)

            viewModel.onEvent(SearchEvent.QueryChanged("test"))
            advanceTimeBy(350)

            val resultsState = awaitItem()
            assertTrue(resultsState.body is SearchBody.Results)
            assertEquals(1, (resultsState.body as SearchBody.Results).items.size)
        }
    }

    @Test
    fun emptyResult_givesEmpty() = runTest {
        val repo = FakeNoteRepository()
        repo.notesFlow.value = emptyList()
        val indexStatus = FakeIndexStatus()
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val savedStateHandle = SavedStateHandle()

        val viewModel = SearchViewModel(savedStateHandle, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(SearchBody.Idle, awaitItem().body)

            viewModel.onEvent(SearchEvent.QueryChanged("missing"))
            advanceTimeBy(350)

            val emptyState = awaitItem()
            assertEquals(SearchBody.Empty, emptyState.body)
        }
    }

    @Test
    fun isIndexing_followsIndexStatus() = runTest {
        val repo = FakeNoteRepository()
        val indexStatus = FakeIndexStatus(MutableStateFlow(false))
        val embedder = FakeTextEmbedder { _, _, _ -> com.example.yaad.feature.meaning.domain.EmbedResult.Ready(floatArrayOf(1f)) }
        val store = FakeChunkStore()
        val settingsSource = FakeChunkSettingsSource()
        val searchNotes = SearchNotes(embedder, store, repo, settingsSource, mainDispatcherRule.testDispatcher)
        val savedStateHandle = SavedStateHandle()

        val viewModel = SearchViewModel(savedStateHandle, searchNotes, repo, indexStatus, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            val state1 = awaitItem()
            assertFalse(state1.isIndexing)

            indexStatus.isIndexing.value = true
            val state2 = awaitItem()
            assertTrue(state2.isIndexing)
        }
    }
}
