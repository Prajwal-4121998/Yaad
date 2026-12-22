package com.example.yaad.feature.search.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.ChunkReader
import com.example.yaad.feature.search.domain.ChunkSettings
import com.example.yaad.feature.search.domain.ChunkSettingsSource
import com.example.yaad.feature.search.domain.EvaluateSearch
import com.example.yaad.feature.search.domain.EvaluationResult
import com.example.yaad.feature.search.domain.IndexRequester
import com.example.yaad.feature.search.domain.IndexStatus
import com.example.yaad.feature.search.domain.Probe
import com.example.yaad.feature.search.domain.ProbeStore
import com.example.yaad.feature.search.domain.SearchMode
import com.example.yaad.feature.search.domain.SearchNotes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProbeItem(
    val probe: Probe,
    val noteTitle: String
)

data class NotePickerItem(
    val id: Long,
    val title: String
)

sealed interface TestRunState {
    data object NotRun : TestRunState
    data object Running : TestRunState
    data class Done(val results: Map<SearchMode, EvaluationResult>) : TestRunState
}

data class IndexStats(
    val notesCount: Int,
    val chunksCount: Int
)

data class TestSearchUiState(
    val probes: List<ProbeItem> = emptyList(),
    val skippedCount: Int = 0,
    val notes: List<NotePickerItem> = emptyList(),
    val selectedChunkSize: Int = 600,
    val indexStats: IndexStats = IndexStats(0, 0),
    val isIndexing: Boolean = false,
    val runState: TestRunState = TestRunState.NotRun,
    val currentQuestion: String = "",
    val selectedNoteId: Long? = null
)

sealed interface TestSearchEvent {
    data class QuestionChanged(val question: String) : TestSearchEvent
    data class NotePicked(val noteId: Long) : TestSearchEvent
    data object AddProbe : TestSearchEvent
    data class RemoveProbe(val probe: Probe) : TestSearchEvent
    data class ChunkSizeSelected(val size: Int) : TestSearchEvent
    data object Rebuild : TestSearchEvent
    data object Run : TestSearchEvent
}

@HiltViewModel
class TestSearchViewModel @Inject constructor(
    private val probeStore: ProbeStore,
    private val chunkReader: ChunkReader,
    private val chunkSettingsSource: ChunkSettingsSource,
    private val indexRequester: IndexRequester,
    private val evaluateSearch: EvaluateSearch,
    private val searchNotes: SearchNotes,
    private val noteRepository: NoteRepository,
    indexStatus: IndexStatus,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val probesFlow = MutableStateFlow<List<Probe>>(emptyList())
    private val runStateFlow = MutableStateFlow<TestRunState>(TestRunState.NotRun)
    private val currentQuestionFlow = MutableStateFlow("")
    private val selectedNoteIdFlow = MutableStateFlow<Long?>(null)
    private val selectedChunkSizeFlow = MutableStateFlow(chunkSettingsSource.current().maxChars)
    private val indexStatsFlow = MutableStateFlow(IndexStats(0, 0))

    init {
        viewModelScope.launch(ioDispatcher) {
            try {
                val loaded = probeStore.load()
                probesFlow.value = loaded
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}

            loadStats()
        }

        viewModelScope.launch {
            var wasIndexing = false
            indexStatus.isIndexing.collect { isIndexing ->
                if (wasIndexing && !isIndexing) {
                    loadStats()
                }
                wasIndexing = isIndexing
            }
        }
    }

    private suspend fun loadStats() {
        try {
            val settingsKey = chunkSettingsSource.current().key
            val chunks = chunkReader.counts(settingsKey)
            val notesIds = chunkReader.indexedNoteIds(settingsKey)
            indexStatsFlow.value = IndexStats(notesCount = notesIds.size, chunksCount = chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {}
    }

    fun onEvent(event: TestSearchEvent) {
        when (event) {
            is TestSearchEvent.QuestionChanged -> {
                currentQuestionFlow.value = event.question
            }
            is TestSearchEvent.NotePicked -> {
                selectedNoteIdFlow.value = event.noteId
            }
            is TestSearchEvent.AddProbe -> {
                val q = currentQuestionFlow.value.trim()
                val noteId = selectedNoteIdFlow.value
                if (q.isNotEmpty() && noteId != null) {
                    val newProbe = Probe(question = q, noteId = noteId)
                    val updated = probesFlow.value + newProbe
                    probesFlow.value = updated
                    currentQuestionFlow.value = ""
                    viewModelScope.launch(ioDispatcher) {
                        probeStore.save(updated)
                    }
                }
            }
            is TestSearchEvent.RemoveProbe -> {
                val updated = probesFlow.value.filter { it != event.probe }
                probesFlow.value = updated
                viewModelScope.launch(ioDispatcher) {
                    probeStore.save(updated)
                }
            }
            is TestSearchEvent.ChunkSizeSelected -> {
                selectedChunkSizeFlow.value = event.size
            }
            is TestSearchEvent.Rebuild -> {
                val size = selectedChunkSizeFlow.value
                chunkSettingsSource.update(ChunkSettings(maxChars = size, overlap = 100))
                indexRequester.requestIndex()
                viewModelScope.launch(ioDispatcher) {
                    loadStats()
                }
            }
            is TestSearchEvent.Run -> {
                val probes = probesFlow.value
                if (probes.isEmpty()) return
                runStateFlow.value = TestRunState.Running
                viewModelScope.launch(ioDispatcher) {
                    try {
                        val notes = noteRepository.getNotes()
                        val validNoteIds = notes.map { it.id }.toSet()
                        val validProbes = probes.filter { it.noteId in validNoteIds }

                        val results = evaluateSearch(validProbes) { query, mode ->
                            when (mode) {
                                SearchMode.WORDS -> searchNotes.byWords(query)
                                SearchMode.MEANING -> searchNotes.byMeaning(query).hits
                                SearchMode.BOTH -> searchNotes.search(query).hits
                            }
                        }
                        runStateFlow.value = TestRunState.Done(results)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        runStateFlow.value = TestRunState.Done(emptyMap())
                    }
                }
            }
        }
    }

    private data class First4(
        val probes: List<Probe>,
        val question: String,
        val selectedNoteId: Long?,
        val chunkSize: Int
    )

    private data class Last4(
        val stats: IndexStats,
        val runState: TestRunState,
        val isIndexing: Boolean,
        val notes: List<com.example.yaad.feature.notes.domain.Note>
    )

    val uiState: StateFlow<TestSearchUiState> = combine(
        combine(probesFlow, currentQuestionFlow, selectedNoteIdFlow, selectedChunkSizeFlow) { p, q, s, c ->
            First4(p, q, s, c)
        },
        combine(indexStatsFlow, runStateFlow, indexStatus.isIndexing, noteRepository.observeNotes()) { stats, runState, isIndexing, notes ->
            Last4(stats, runState, isIndexing, notes)
        }
    ) { first, last ->
        val probes = first.probes
        val question = first.question
        val selectedNoteId = first.selectedNoteId
        val chunkSize = first.chunkSize

        val stats = last.stats
        val runState = last.runState
        val isIndexing = last.isIndexing
        val notes = last.notes

        val actualNotesMap = notes.associateBy { it.id }
        val pickerItems = notes.map { NotePickerItem(it.id, it.title) }

        var skipped = 0
        val probeItems = probes.mapNotNull { probe ->
            val note = actualNotesMap[probe.noteId]
            if (note == null) {
                skipped++
                null
            } else {
                ProbeItem(probe = probe, noteTitle = note.title)
            }
        }

        TestSearchUiState(
            probes = probeItems,
            skippedCount = skipped,
            notes = pickerItems,
            selectedChunkSize = chunkSize,
            indexStats = stats,
            isIndexing = isIndexing,
            runState = runState,
            currentQuestion = question,
            selectedNoteId = selectedNoteId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TestSearchUiState()
    )
}
