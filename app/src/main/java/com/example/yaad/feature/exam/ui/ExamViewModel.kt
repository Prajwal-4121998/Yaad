package com.example.yaad.feature.exam.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.exam.domain.ExamCases
import com.example.yaad.feature.exam.domain.ExamHistory
import com.example.yaad.feature.exam.domain.ExamResultsHolder
import com.example.yaad.feature.exam.domain.ExamRunner
import com.example.yaad.feature.exam.domain.RunRecord
import com.example.yaad.feature.exam.domain.GradeVerdict
import com.example.yaad.feature.exam.domain.buildReportCard
import com.example.yaad.feature.exam.domain.regressions
import com.example.yaad.feature.exam.domain.takeExam
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.time.TimeSource

@HiltViewModel
class ExamViewModel @Inject constructor(
    private val examRunner: ExamRunner,
    private val examHistory: ExamHistory,
    private val examResultsHolder: ExamResultsHolder,
    private val clock: Clock,
    private val timeSource: TimeSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        viewModelScope.launch(ioDispatcher) {
            try {
                val history = examHistory.load()
                _uiState.update { it.copy(history = history) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // ignore load errors
            }
        }
    }

    fun onEvent(event: ExamEvent) {
        when (event) {
            is ExamEvent.LabelChanged -> {
                _uiState.update { it.copy(label = event.label) }
            }
            is ExamEvent.RunTapped -> {
                handleRun()
            }
            is ExamEvent.RowTapped -> {
                val currentExpanded = _uiState.value.expandedId
                val newExpanded = if (currentExpanded == event.id) null else event.id
                _uiState.update { it.copy(expandedId = newExpanded) }
            }
        }
    }

    private fun handleRun() {
        if (_uiState.value.progress != null) return // ignore second tap

        val currentState = _uiState.value
        val effectiveLabel = if (currentState.label.isBlank()) "run" else currentState.label

        _uiState.update {
            it.copy(
                progress = ExamProgress(0, ExamCases.cases.size),
                report = null,
                results = emptyList(),
                problem = null
            )
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val results = examRunner.withNotebook { ask ->
                    takeExam(
                        cases = ExamCases.cases,
                        ask = ask,
                        timeSource = timeSource,
                        onProgress = { done, total ->
                            _uiState.update { it.copy(progress = ExamProgress(done, total)) }
                        }
                    )
                }
                examResultsHolder.setResults(results)

                val report = buildReportCard(effectiveLabel, results)
                val currentHistory = examHistory.load()
                val regs = regressions(currentHistory, results)

                val record = RunRecord(
                    label = effectiveLabel,
                    time = clock.millis(),
                    score = report.score,
                    total = report.total,
                    errors = report.errors,
                    passedIds = results.filter { it.verdict == GradeVerdict.PASS }.map { it.case.id },
                    settings = examRunner.settings
                )

                examHistory.append(record)
                val updatedHistory = examHistory.load()

                _uiState.update {
                    it.copy(
                        progress = null,
                        report = report,
                        results = results,
                        regressionList = regs,
                        history = updatedHistory,
                        problem = null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(progress = null) }
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        progress = null,
                        problem = ExamProblem.CRASH
                    )
                }
            }
        }
    }
}
