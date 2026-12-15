package com.example.yaad.feature.snap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.snap.domain.NoteDraft
import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import com.example.yaad.feature.snap.domain.PhotoReader
import com.example.yaad.feature.snap.domain.PhotoResult
import com.example.yaad.feature.snap.domain.toNote
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class ReviewForm(
    val kind: NoteKind,
    val title: String,
    val text: String,
    val date: LocalDate?,
    val amountText: String,
    val todosText: String,
    val photoPath: String?
)

sealed interface SnapUiState {
    data object Idle : SnapUiState
    data object Reading : SnapUiState
    data object Unreadable : SnapUiState
    data object Saved : SnapUiState
    data class Review(
        val form: ReviewForm,
        val unsure: List<String>,
        val amountInvalid: Boolean = false,
        val saveFailed: Boolean = false,
        val isSaving: Boolean = false
    ) : SnapUiState
    data class Error(val reason: PhotoReadFailure) : SnapUiState
}

sealed interface SnapEvent {
    data class PhotoPicked(val uri: String) : SnapEvent
    data class TitleChanged(val title: String) : SnapEvent
    data class TextChanged(val text: String) : SnapEvent
    data class DateChanged(val date: LocalDate?) : SnapEvent
    data class AmountChanged(val amount: String) : SnapEvent
    data class TodosChanged(val todos: String) : SnapEvent
    data object SaveClicked : SnapEvent
    data object DiscardClicked : SnapEvent
    data object RetakeClicked : SnapEvent
    data object RetryClicked : SnapEvent
}

@HiltViewModel
class SnapViewModel @Inject constructor(
    private val photoReader: PhotoReader,
    private val noteRepository: NoteRepository,
    private val clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow<SnapUiState>(SnapUiState.Idle)
    val uiState: StateFlow<SnapUiState> = _uiState.asStateFlow()

    private var readJob: Job? = null
    private var currentPhotoUri: String? = null
    private var isSaving = false

    fun onEvent(event: SnapEvent) {
        when (event) {
            is SnapEvent.PhotoPicked -> {
                readPhoto(event.uri)
            }
            is SnapEvent.TitleChanged -> {
                updateReviewForm { it.copy(title = event.title) }
            }
            is SnapEvent.TextChanged -> {
                updateReviewForm { it.copy(text = event.text) }
            }
            is SnapEvent.DateChanged -> {
                updateReviewForm { it.copy(date = event.date) }
            }
            is SnapEvent.AmountChanged -> {
                updateReviewForm { it.copy(amountText = event.amount) }
            }
            is SnapEvent.TodosChanged -> {
                updateReviewForm { it.copy(todosText = event.todos) }
            }
            SnapEvent.SaveClicked -> {
                saveNote()
            }
            SnapEvent.DiscardClicked -> {
                readJob?.cancel()
                _uiState.value = SnapUiState.Idle
            }
            SnapEvent.RetakeClicked -> {
                _uiState.value = SnapUiState.Idle
            }
            SnapEvent.RetryClicked -> {
                currentPhotoUri?.let { readPhoto(it) }
            }
        }
    }

    private fun readPhoto(uri: String) {
        readJob?.cancel()
        currentPhotoUri = uri
        readJob = viewModelScope.launch {
            _uiState.value = SnapUiState.Reading
            try {
                val result = photoReader.read(uri)
                when (result) {
                    is PhotoResult.Unreadable -> {
                        _uiState.value = SnapUiState.Unreadable
                    }
                    is PhotoResult.Read -> {
                        val amountText = result.draft.amount?.let { amt ->
                            if (amt == amt.toLong().toDouble()) {
                                amt.toLong().toString()
                            } else {
                                amt.toString()
                            }
                        } ?: ""
                        val form = ReviewForm(
                            kind = result.draft.kind,
                            title = result.draft.title,
                            text = result.draft.text,
                            date = result.draft.date,
                            amountText = amountText,
                            todosText = result.draft.todos.joinToString("\n"),
                            photoPath = result.draft.photoPath ?: uri
                        )
                        _uiState.value = SnapUiState.Review(form = form, unsure = result.unsure)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: PhotoReadException) {
                _uiState.value = SnapUiState.Error(e.reason)
            } catch (e: Exception) {
                _uiState.value = SnapUiState.Error(PhotoReadFailure.UNKNOWN)
            }
        }
    }

    private fun updateReviewForm(update: (ReviewForm) -> ReviewForm) {
        val state = _uiState.value
        if (state is SnapUiState.Review) {
            _uiState.value = state.copy(
                form = update(state.form),
                amountInvalid = false,
                saveFailed = false
            )
        }
    }

    private fun saveNote() {
        val state = _uiState.value
        if (state !is SnapUiState.Review || isSaving) return

        val form = state.form
        val parsedAmount = if (form.amountText.isBlank()) {
            null
        } else {
            val d = form.amountText.toDoubleOrNull()
            if (d == null || d <= 0.0) {
                _uiState.value = state.copy(amountInvalid = true, saveFailed = false)
                return
            }
            d
        }

        val todos = form.todosText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val note = NoteDraft(
            kind = form.kind,
            title = form.title,
            text = form.text,
            date = form.date,
            amount = parsedAmount,
            todos = todos,
            photoPath = form.photoPath
        ).toNote(clock.instant())

        isSaving = true
        _uiState.value = state.copy(amountInvalid = false, saveFailed = false)
        viewModelScope.launch {
            try {
                noteRepository.save(note)
                _uiState.value = SnapUiState.Saved
            } catch (e: CancellationException) {
                isSaving = false
                throw e
            } catch (e: Exception) {
                isSaving = false
                val currentState = _uiState.value
                if (currentState is SnapUiState.Review) {
                    _uiState.value = currentState.copy(saveFailed = true)
                }
            }
        }
    }
}
