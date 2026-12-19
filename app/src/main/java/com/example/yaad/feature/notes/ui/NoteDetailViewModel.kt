package com.example.yaad.feature.notes.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.feature.meaning.domain.FindSimilarNotes
import com.example.yaad.feature.meaning.domain.SimilarNotesResult
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.navigation.NoteDetailKey
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SimilarUiState {
    data object Loading : SimilarUiState
    data object Empty : SimilarUiState
    data class Ready(val items: List<SimilarItem>) : SimilarUiState
    data class ModelMissing(val folderPath: String, val fileName: String) : SimilarUiState
    data object Failed : SimilarUiState
}

data class SimilarItem(
    val noteId: Long = 0L,
    val title: String,
    val score: Float
)

sealed interface NoteDetailUiState {
    data object Loading : NoteDetailUiState
    data object NotFound : NoteDetailUiState
    data class Content(val note: Note, val similar: SimilarUiState, val highlight: String = "") : NoteDetailUiState
}

sealed interface NoteDetailEvent {
    data object Retry : NoteDetailEvent
}

sealed interface NoteDetailEffect {
    data object Close : NoteDetailEffect
}

@HiltViewModel
class NoteDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val noteRepository: NoteRepository,
    private val findSimilarNotes: FindSimilarNotes
) : ViewModel() {

    private val initialNoteId: Long = savedStateHandle.get<NoteDetailKey>("key")?.noteId
        ?: savedStateHandle.get<Long>("noteId")
        ?: savedStateHandle.get<String>("noteId")?.toLongOrNull()
        ?: savedStateHandle.get<Long>("id")
        ?: savedStateHandle.get<String>("id")?.toLongOrNull()
        ?: 0L

    private val initialHighlight: String = savedStateHandle.get<NoteDetailKey>("key")?.highlight
        ?: savedStateHandle.get<String>("highlight")
        ?: ""

    private val _noteId = MutableStateFlow(initialNoteId)
    private val _highlight = MutableStateFlow(initialHighlight)
    private val _currentNote = MutableStateFlow<Note?>(null)
    private val _allNotes = MutableStateFlow<List<Note>>(emptyList())

    private val _uiState = MutableStateFlow<NoteDetailUiState>(NoteDetailUiState.Loading)
    val uiState: StateFlow<NoteDetailUiState> = _uiState.asStateFlow()

    private val _effects = Channel<NoteDetailEffect>(Channel.BUFFERED)
    val effects: Flow<NoteDetailEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            _noteId.collect { id ->
                if (id <= 0L) {
                    _uiState.value = NoteDetailUiState.NotFound
                } else {
                    var hasAnswered = false
                    noteRepository.observeNotes().collect { notes ->
                        _allNotes.value = notes
                        val note = notes.find { it.id == id }
                        _currentNote.value = note
                        if (note == null) {
                            if (hasAnswered) {
                                _effects.trySend(NoteDetailEffect.Close)
                            } else {
                                _uiState.value = NoteDetailUiState.NotFound
                            }
                        } else {
                            val currentSimilar = (_uiState.value as? NoteDetailUiState.Content)?.similar ?: SimilarUiState.Loading
                            _uiState.value = NoteDetailUiState.Content(note, currentSimilar, _highlight.value)
                            if (currentSimilar is SimilarUiState.Loading) {
                                computeSimilar(note, notes)
                            }
                        }
                        hasAnswered = true
                    }
                }
            }
        }
    }

    fun setNoteId(id: Long, highlight: String = "") {
        if (highlight.isNotEmpty()) {
            _highlight.value = highlight
        }
        _noteId.value = id
    }

    fun onEvent(event: NoteDetailEvent) {
        when (event) {
            NoteDetailEvent.Retry -> {
                val note = _currentNote.value
                val notes = _allNotes.value
                if (note != null) {
                    computeSimilar(note, notes)
                }
            }
        }
    }

    private fun computeSimilar(note: Note, all: List<Note>) {
        val currentContent = _uiState.value as? NoteDetailUiState.Content
        if (currentContent != null) {
            _uiState.value = currentContent.copy(similar = SimilarUiState.Loading)
        }
        viewModelScope.launch {
            try {
                val result = findSimilarNotes(note, all)
                val newSimilar = when (result) {
                    is SimilarNotesResult.Found -> {
                        if (result.notes.isEmpty()) {
                            SimilarUiState.Empty
                        } else {
                            SimilarUiState.Ready(result.notes.map { SimilarItem(it.note.id, it.note.title, it.score) })
                        }
                    }
                    is SimilarNotesResult.ModelMissing -> SimilarUiState.ModelMissing(result.folderPath, result.fileName)
                    SimilarNotesResult.Failed -> SimilarUiState.Failed
                }
                val contentState = _uiState.value as? NoteDetailUiState.Content
                if (contentState != null) {
                    _uiState.value = contentState.copy(similar = newSimilar)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val contentState = _uiState.value as? NoteDetailUiState.Content
                if (contentState != null) {
                    _uiState.value = contentState.copy(similar = SimilarUiState.Failed)
                }
            }
        }
    }
}
