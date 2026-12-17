package com.example.yaad.feature.snap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.snap.domain.SizeBenchmark
import com.example.yaad.feature.snap.domain.SizeResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SizeLabUiState {
    data object Idle : SizeLabUiState
    data object Running : SizeLabUiState
    data class Done(val results: List<SizeResult>) : SizeLabUiState
    data object Error : SizeLabUiState
}

sealed interface SizeLabEvent {
    data class RunClicked(val photoUri: String) : SizeLabEvent
    data object CancelClicked : SizeLabEvent
}

@HiltViewModel
class SizeLabViewModel @Inject constructor(
    private val sizeBenchmark: SizeBenchmark,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow<SizeLabUiState>(SizeLabUiState.Idle)
    val uiState: StateFlow<SizeLabUiState> = _uiState.asStateFlow()

    private var benchmarkJob: Job? = null

    fun onEvent(event: SizeLabEvent) {
        when (event) {
            is SizeLabEvent.RunClicked -> {
                benchmarkJob?.cancel()
                _uiState.value = SizeLabUiState.Running
                benchmarkJob = viewModelScope.launch(ioDispatcher) {
                    try {
                        val results = sizeBenchmark.compare(event.photoUri)
                        _uiState.value = SizeLabUiState.Done(results)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.value = SizeLabUiState.Error
                    }
                }
            }
            SizeLabEvent.CancelClicked -> {
                benchmarkJob?.cancel()
                benchmarkJob = null
                _uiState.value = SizeLabUiState.Idle
            }
        }
    }
}
