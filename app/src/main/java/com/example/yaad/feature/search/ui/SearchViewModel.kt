package com.example.yaad.feature.search.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.IndexStatus
import com.example.yaad.feature.search.domain.NoteHit
import com.example.yaad.feature.search.domain.SearchMode
import com.example.yaad.feature.search.domain.SearchNotes
import com.example.yaad.navigation.SearchKey
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

sealed interface SearchBody {
    data object Idle : SearchBody
    data object Loading : SearchBody
    data class Results(val items: List<SearchItem>) : SearchBody
    data object Empty : SearchBody
}

data class SearchItem(
    val noteId: Long,
    val title: String,
    val createdAt: Instant,
    val snippet: String,
    val cosine: Float,
    val wordCount: Int
)

data class SearchUiState(
    val query: String = "",
    val mode: SearchMode = SearchMode.BOTH,
    val isIndexing: Boolean = false,
    val meaningAvailable: Boolean = true,
    val body: SearchBody = SearchBody.Idle
)

sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data class ModeChanged(val mode: SearchMode) : SearchEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val searchNotes: SearchNotes,
    private val noteRepository: NoteRepository,
    indexStatus: IndexStatus,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val initialQuery: String = savedStateHandle.get<SearchKey>("key")?.query
        ?: savedStateHandle.get<String>("query")
        ?: ""

    private val queryFlow = MutableStateFlow(initialQuery)
    private val modeFlow = MutableStateFlow(SearchMode.BOTH)

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> {
                queryFlow.value = event.query
            }
            is SearchEvent.ModeChanged -> {
                modeFlow.value = event.mode
            }
        }
    }

    private val searchResultsFlow = combine(
        queryFlow.debounce(300),
        modeFlow
    ) { query, mode ->
        Pair(query, mode)
    }.mapLatest { (query, mode) ->
        if (query.isBlank()) {
            Pair(emptyList<NoteHit>(), true)
        } else {
            try {
                when (mode) {
                    SearchMode.WORDS -> {
                        val hits = searchNotes.byWords(query)
                        Pair(hits, true)
                    }
                    SearchMode.MEANING -> {
                        val res = searchNotes.byMeaning(query)
                        Pair(res.hits, res.meaningAvailable)
                    }
                    SearchMode.BOTH -> {
                        val res = searchNotes.search(query)
                        Pair(res.hits, res.meaningAvailable)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Pair(emptyList(), true)
            }
        }
    }.flowOn(ioDispatcher)

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        modeFlow,
        indexStatus.isIndexing,
        searchResultsFlow,
        noteRepository.observeNotes()
    ) { query, mode, isIndexing, (hits, meaningAvailable), notes ->
        val body = if (query.isBlank()) {
            SearchBody.Idle
        } else {
            val notesMap = notes.associateBy { it.id }
            val items = hits.mapNotNull { hit ->
                val note = notesMap[hit.noteId] ?: return@mapNotNull null
                SearchItem(
                    noteId = hit.noteId,
                    title = note.title,
                    createdAt = note.createdAt,
                    snippet = hit.bestChunkText,
                    cosine = hit.cosine,
                    wordCount = hit.wordCount
                )
            }
            if (items.isEmpty()) {
                SearchBody.Empty
            } else {
                SearchBody.Results(items)
            }
        }

        SearchUiState(
            query = query,
            mode = mode,
            isIndexing = isIndexing,
            meaningAvailable = meaningAvailable,
            body = body
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )
}
