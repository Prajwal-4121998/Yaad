package com.example.yaad.feature.snap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.snap.domain.SizeBenchmark
import com.example.yaad.feature.snap.domain.SizeResult
import dagger.hilt.android.lifecycle.HiltViewModel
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
    data class PhotoPicked(val uri: String) : SizeLabEvent
    data object RunAgain : SizeLabEvent
}

@HiltViewModel
class SizeLabViewModel @Inject constructor(
    private val sizeBenchmark: SizeBenchmark,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow<SizeLabUiState>(SizeLabUiState.Idle)
    val uiState: StateFlow<SizeLabUiState> = _uiState.asStateFlow()

    private var benchmarkJob: Job? = null
    private var lastUri: String? = null

    fun onEvent(event: SizeLabEvent) {
        when (event) {
            is SizeLabEvent.PhotoPicked -> {
                runBenchmark(event.uri)
            }
            SizeLabEvent.RunAgain -> {
                lastUri?.let { runBenchmark(it) } ?: run {
                    _uiState.value = SizeLabUiState.Idle
                }
            }
        }
    }

    private fun runBenchmark(uri: String) {
        lastUri = uri
        benchmarkJob?.cancel()
        _uiState.value = SizeLabUiState.Running
        benchmarkJob = viewModelScope.launch(ioDispatcher) {
            try {
                val results = sizeBenchmark.compare(uri)
                _uiState.value = SizeLabUiState.Done(results)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = SizeLabUiState.Error
            }
        }
    }
}
