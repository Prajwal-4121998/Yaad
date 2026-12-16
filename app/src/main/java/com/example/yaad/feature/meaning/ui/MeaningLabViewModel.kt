package com.example.yaad.feature.meaning.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.feature.meaning.domain.CompareResult
import com.example.yaad.feature.meaning.domain.CompareTexts
import com.example.yaad.feature.meaning.domain.DefaultTestPairs
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ComparisonItem(
    val id: String = UUID.randomUUID().toString(),
    val a: String,
    val b: String,
    val score: Float,
    val same: Boolean? = null
)

sealed interface MeaningModelState {
    data object Ready : MeaningModelState
    data class ModelMissing(val folderPath: String, val fileName: String) : MeaningModelState
    data object Failed : MeaningModelState
}

data class MeaningLabUiState(
    val textA: String = "",
    val textB: String = "",
    val comparing: Boolean = false,
    val lastScore: Float? = null,
    val history: List<ComparisonItem> = emptyList(),
    val lowestSame: ComparisonItem? = null,
    val highestDifferent: ComparisonItem? = null,
    val modelState: MeaningModelState = MeaningModelState.Ready
)

sealed interface MeaningLabEvent {
    data class TextAChanged(val text: String) : MeaningLabEvent
    data class TextBChanged(val text: String) : MeaningLabEvent
    data object Compare : MeaningLabEvent
    data class SetSame(val id: String, val same: Boolean?) : MeaningLabEvent
    data object LoadTestPairs : MeaningLabEvent
}

@HiltViewModel
class MeaningLabViewModel @Inject constructor(
    private val compareTexts: CompareTexts
) : ViewModel() {

    private val _uiState = MutableStateFlow(MeaningLabUiState())
    val uiState: StateFlow<MeaningLabUiState> = _uiState.asStateFlow()

    fun onEvent(event: MeaningLabEvent) {
        when (event) {
            is MeaningLabEvent.TextAChanged -> {
                _uiState.value = _uiState.value.copy(textA = event.text)
            }
            is MeaningLabEvent.TextBChanged -> {
                _uiState.value = _uiState.value.copy(textB = event.text)
            }
            MeaningLabEvent.Compare -> {
                compareCurrentTexts()
            }
            is MeaningLabEvent.SetSame -> {
                updateItemSame(event.id, event.same)
            }
            MeaningLabEvent.LoadTestPairs -> {
                loadTestPairs()
            }
        }
    }

    private fun compareCurrentTexts() {
        val state = _uiState.value
        if (state.comparing) return
        _uiState.value = state.copy(comparing = true)
        viewModelScope.launch {
            try {
                val result = compareTexts(state.textA, state.textB)
                when (result) {
                    is CompareResult.Score -> {
                        val score = result.value
                        val newItem = ComparisonItem(
                            a = state.textA,
                            b = state.textB,
                            score = score,
                            same = null
                        )
                        val updatedHistory = (state.history + newItem).sortedByDescending { it.score }
                        updateStateWithHistory(
                            history = updatedHistory,
                            lastScore = score,
                            comparing = false,
                            modelState = MeaningModelState.Ready
                        )
                    }
                    is CompareResult.ModelMissing -> {
                        _uiState.value = state.copy(
                            comparing = false,
                            modelState = MeaningModelState.ModelMissing(result.folderPath, result.fileName)
                        )
                    }
                    CompareResult.Failed -> {
                        _uiState.value = state.copy(
                            comparing = false,
                            modelState = MeaningModelState.Failed
                        )
                    }
                }
            } catch (e: CancellationException) {
                _uiState.value = _uiState.value.copy(comparing = false)
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    comparing = false,
                    modelState = MeaningModelState.Failed
                )
            }
        }
    }

    private fun updateItemSame(id: String, same: Boolean?) {
        val state = _uiState.value
        val updatedHistory = state.history.map { item ->
            if (item.id == id) item.copy(same = same) else item
        }.sortedByDescending { it.score }
        updateStateWithHistory(
            history = updatedHistory,
            lastScore = state.lastScore,
            comparing = state.comparing,
            modelState = state.modelState
        )
    }

    private fun loadTestPairs() {
        val state = _uiState.value
        if (state.comparing) return
        _uiState.value = state.copy(comparing = true)
        viewModelScope.launch {
            try {
                val newItems = mutableListOf<ComparisonItem>()
                var modelState: MeaningModelState = MeaningModelState.Ready

                for (pair in DefaultTestPairs.pairs) {
                    val result = compareTexts(pair.a, pair.b)
                    when (result) {
                        is CompareResult.Score -> {
                            newItems.add(
                                ComparisonItem(
                                    a = pair.a,
                                    b = pair.b,
                                    score = result.value,
                                    same = pair.same
                                )
                            )
                        }
                        is CompareResult.ModelMissing -> {
                            modelState = MeaningModelState.ModelMissing(result.folderPath, result.fileName)
                            break
                        }
                        CompareResult.Failed -> {
                            modelState = MeaningModelState.Failed
                            break
                        }
                    }
                }

                val updatedHistory = (state.history + newItems).sortedByDescending { it.score }
                updateStateWithHistory(
                    history = updatedHistory,
                    lastScore = newItems.lastOrNull()?.score ?: state.lastScore,
                    comparing = false,
                    modelState = modelState
                )
            } catch (e: CancellationException) {
                _uiState.value = _uiState.value.copy(comparing = false)
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    comparing = false,
                    modelState = MeaningModelState.Failed
                )
            }
        }
    }

    private fun updateStateWithHistory(
        history: List<ComparisonItem>,
        lastScore: Float?,
        comparing: Boolean,
        modelState: MeaningModelState
    ) {
        val sortedHistory = history.sortedByDescending { it.score }
        val lowestSame = sortedHistory.filter { it.same == true }.minByOrNull { it.score }
        val highestDifferent = sortedHistory.filter { it.same == false }.maxByOrNull { it.score }

        _uiState.value = _uiState.value.copy(
            history = sortedHistory,
            lastScore = lastScore,
            comparing = comparing,
            lowestSame = lowestSame,
            highestDifferent = highestDifferent,
            modelState = modelState
        )
    }
}
