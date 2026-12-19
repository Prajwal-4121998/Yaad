package com.example.yaad.feature.ask.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.ask.domain.AskException
import com.example.yaad.feature.ask.domain.AskStage
import com.example.yaad.feature.ask.domain.NotesAnswer
import com.example.yaad.feature.ask.domain.NotesAsker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AskViewModel @Inject constructor(
    private val notesAsker: NotesAsker,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(AskUiState())
    val uiState: StateFlow<AskUiState> = _uiState.asStateFlow()

    private val _effects = Channel<AskEffect>(Channel.BUFFERED)
    val effects: Flow<AskEffect> = _effects.receiveAsFlow()

    fun onEvent(event: AskEvent) {
        when (event) {
            is AskEvent.DraftChanged -> {
                _uiState.update { it.copy(draft = event.draft) }
            }
            is AskEvent.ExampleChosen -> {
                _uiState.update { it.copy(draft = event.text) }
            }
            is AskEvent.Send -> {
                handleSend()
            }
            is AskEvent.Retry -> {
                handleRetry(event.turnId)
            }
            is AskEvent.OpenSource -> {
                handleOpenSource(event.turnId, event.citationIndex)
            }
            is AskEvent.SearchInstead -> {
                handleSearchInstead(event.turnId)
            }
        }
    }

    private fun handleSend() {
        val currentDraft = _uiState.value.draft
        if (currentDraft.isBlank()) return
        if (_uiState.value.turns.any { it.status is AskTurn.Status.Working }) return

        val question = currentDraft
        val turnId = UUID.randomUUID().toString()
        val newTurn = AskTurn(
            id = turnId,
            question = question,
            status = AskTurn.Status.Working(AskStage.Searching)
        )

        _uiState.update { state ->
            state.copy(
                turns = state.turns + newTurn,
                draft = ""
            )
        }

        executeAsk(turnId, question)
    }

    private fun handleRetry(turnId: String) {
        val turn = _uiState.value.turns.find { it.id == turnId } ?: return
        if (turn.status is AskTurn.Status.Working) return

        updateTurnStatus(turnId, AskTurn.Status.Working(AskStage.Searching))
        executeAsk(turnId, turn.question)
    }

    private fun handleOpenSource(turnId: String, citationIndex: Int) {
        val turn = _uiState.value.turns.find { it.id == turnId } ?: return
        val status = turn.status as? AskTurn.Status.Grounded ?: return
        val citation = status.citations.getOrNull(citationIndex) ?: return
        _effects.trySend(AskEffect.OpenNote(citation.source.note.id, citation.quote))
    }

    private fun handleSearchInstead(turnId: String) {
        val turn = _uiState.value.turns.find { it.id == turnId } ?: return
        _effects.trySend(AskEffect.OpenSearch(turn.question))
    }

    private fun executeAsk(turnId: String, question: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val result = notesAsker.ask(question) { stage ->
                    updateTurnStatus(turnId, AskTurn.Status.Working(stage))
                }
                val finalStatus = when (val answer = result.answer) {
                    is NotesAnswer.Grounded -> AskTurn.Status.Grounded(
                        text = answer.text,
                        citations = answer.citations,
                        sentCount = result.sentCount
                    )
                    is NotesAnswer.NotInNotes -> AskTurn.Status.NotInNotes(
                        reason = answer.reason,
                        sentCount = result.sentCount
                    )
                }
                updateTurnStatus(turnId, finalStatus)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AskException) {
                handleFailure(turnId, e.retryable, question)
            } catch (e: Exception) {
                handleFailure(turnId, retryable = true, question = question)
            }
        }
    }

    private fun updateTurnStatus(turnId: String, status: AskTurn.Status) {
        _uiState.update { state ->
            val updatedTurns = state.turns.map { turn ->
                if (turn.id == turnId) {
                    turn.copy(status = status)
                } else {
                    turn
                }
            }
            state.copy(turns = updatedTurns)
        }
    }

    private fun handleFailure(turnId: String, retryable: Boolean, question: String) {
        _uiState.update { state ->
            val updatedTurns = state.turns.map { turn ->
                if (turn.id == turnId) {
                    turn.copy(status = AskTurn.Status.Failed(retryable))
                } else {
                    turn
                }
            }
            val restoredDraft = if (state.draft.isEmpty()) question else state.draft
            state.copy(turns = updatedTurns, draft = restoredDraft)
        }
    }
}
