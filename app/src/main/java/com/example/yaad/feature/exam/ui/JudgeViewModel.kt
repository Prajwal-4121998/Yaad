package com.example.yaad.feature.exam.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.exam.domain.AgreementPair
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.ExamResultsHolder
import com.example.yaad.feature.exam.domain.ExamTraps
import com.example.yaad.feature.exam.domain.GradeVerdict
import com.example.yaad.feature.exam.domain.Judge
import com.example.yaad.feature.exam.domain.JudgmentStatus
import com.example.yaad.feature.exam.domain.TrapResult
import com.example.yaad.feature.exam.domain.Verdict
import com.example.yaad.feature.exam.domain.agreement
import com.example.yaad.feature.exam.domain.judgeExam
import com.example.yaad.feature.exam.domain.testTheJudge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface JudgeEvent {
    object TestJudge : JudgeEvent
    data class Grade(val index: Int, val pass: Boolean) : JudgeEvent
    object RunJudge : JudgeEvent
    object Refresh : JudgeEvent
}

enum class JudgeErrorSection {
    TEST_TRAPS,
    RUN_JUDGE
}

data class CaughtAnswer(
    val question: String,
    val answer: String,
    val reason: String
)

data class JudgeUiState(
    val lastRunResults: List<ExamResult> = emptyList(),
    val answeredResults: List<ExamResult> = emptyList(),
    val grades: Map<Int, Boolean> = emptyMap(),
    val trapResults: List<TrapResult> = emptyList(),
    val judgedVerdicts: List<Verdict?> = emptyList(),
    val isBusy: Boolean = false,
    val runJudgeDone: Boolean = false,
    val wordCheckScore: Int? = null,
    val withJudgeScore: Int? = null,
    val notJudgedCount: Int? = null,
    val agreementResult: com.example.yaad.feature.exam.domain.AgreementResult? = null,
    val caughtAnswers: List<CaughtAnswer> = emptyList(),
    val testingTrapsProgress: Pair<Int, Int>? = null,
    val runningJudgeProgress: Pair<Int, Int>? = null,
    val errorSection: JudgeErrorSection? = null
) {
    val allCardsGraded: Boolean
        get() = answeredResults.isNotEmpty() && grades.size == answeredResults.size

    val allTrapsCaught: Boolean
        get() = trapResults.size == 7 && trapResults.all { it.caught }

    val combinedScore: Double?
        get() = agreementResult?.percent
}

@HiltViewModel
class JudgeViewModel @Inject constructor(
    private val judge: Judge,
    private val examResultsHolder: ExamResultsHolder,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val cachedVerdicts = mutableMapOf<Pair<String, String>, Verdict>()

    private val _uiState = MutableStateFlow(JudgeUiState())
    val uiState: StateFlow<JudgeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            examResultsHolder.results.collect { results ->
                loadResults(results ?: emptyList())
            }
        }
    }

    private fun loadResults(results: List<ExamResult>) {
        val currentLast = _uiState.value.lastRunResults
        if (currentLast != results) {
            cachedVerdicts.clear()
            val answered = results.filter { it.reply is ExamReply.Grounded }.take(10)
            _uiState.update {
                it.copy(
                    lastRunResults = results,
                    answeredResults = answered,
                    grades = emptyMap(),
                    judgedVerdicts = emptyList(),
                    runJudgeDone = false,
                    wordCheckScore = null,
                    withJudgeScore = null,
                    notJudgedCount = null,
                    agreementResult = null,
                    caughtAnswers = emptyList(),
                    errorSection = null
                )
            }
        }
    }

    fun onEvent(event: JudgeEvent) {
        loadResults(examResultsHolder.results.value ?: emptyList())
        when (event) {
            is JudgeEvent.Refresh -> {
                // handled by loadResults()
            }
            is JudgeEvent.TestJudge -> {
                if (_uiState.value.isBusy) return
                handleTestJudge()
            }
            is JudgeEvent.Grade -> {
                if (event.index in 0 until _uiState.value.answeredResults.size) {
                    val newGrades = _uiState.value.grades.toMutableMap()
                    newGrades[event.index] = event.pass
                    _uiState.update { it.copy(grades = newGrades) }
                }
            }
            is JudgeEvent.RunJudge -> {
                val state = _uiState.value
                if (state.isBusy || !state.allCardsGraded || !state.allTrapsCaught) return
                handleRunJudge()
            }
        }
    }

    private fun handleTestJudge(pauseMs: Long = 4000) {
        _uiState.update {
            it.copy(
                isBusy = true,
                errorSection = null,
                trapResults = emptyList(),
                testingTrapsProgress = Pair(0, ExamTraps.traps.size)
            )
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                val accumulated = mutableListOf<TrapResult>()
                val trapsResult = testTheJudge(
                    judge = judge,
                    traps = ExamTraps.traps,
                    pauseMs = pauseMs,
                    onProgress = { result, current, total ->
                        accumulated.add(result)
                        _uiState.update { state ->
                            state.copy(
                                trapResults = accumulated.toList(),
                                testingTrapsProgress = Pair(current, total)
                            )
                        }
                    }
                )

                val lastTwo = accumulated.takeLast(2)
                val stoppedAfterTwoFailures = lastTwo.size == 2 && lastTwo.all { it.verdict == null }

                _uiState.update { state ->
                    state.copy(
                        trapResults = trapsResult,
                        caughtAnswers = emptyList(),
                        isBusy = false,
                        testingTrapsProgress = null,
                        errorSection = if (stoppedAfterTwoFailures) JudgeErrorSection.TEST_TRAPS else null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isBusy = false, testingTrapsProgress = null) }
                throw e
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        testingTrapsProgress = null,
                        errorSection = JudgeErrorSection.TEST_TRAPS
                    )
                }
            }
        }
    }

    private fun handleRunJudge(pauseMs: Long = 4000) {
        val state = _uiState.value
        val toJudgeList = state.lastRunResults.filter { it.reply is ExamReply.Grounded && it.verdict == GradeVerdict.PASS }
        val totalToJudge = toJudgeList.size

        _uiState.update {
            it.copy(
                isBusy = true,
                errorSection = null,
                runningJudgeProgress = Pair(0, totalToJudge)
            )
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                var callCount = 0
                var consecutiveNotJudged = 0
                var stoppedEarly = false
                var currentJudgedIndex = 0

                val executingJudge = object : Judge {
                    override suspend fun judge(question: String, answer: String): Verdict? {
                        if (stoppedEarly) return null

                        val key = Pair(question, answer)
                        val cached = cachedVerdicts[key]
                        currentJudgedIndex++
                        _uiState.update { it.copy(runningJudgeProgress = Pair(currentJudgedIndex, totalToJudge)) }

                        if (cached != null) {
                            return cached
                        }

                        if (callCount > 0 && pauseMs > 0) {
                            delay(pauseMs)
                        }
                        callCount++

                        val verdict = try {
                            withTimeoutOrNull(90_000L) {
                                judge.judge(question, answer)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            println(e.javaClass.name)
                            null
                        }

                        if (verdict != null) {
                            cachedVerdicts[key] = verdict
                            consecutiveNotJudged = 0
                        } else {
                            consecutiveNotJudged++
                            if (consecutiveNotJudged >= 2) {
                                stoppedEarly = true
                            }
                        }
                        return verdict
                    }
                }

                val judgments = judgeExam(state.lastRunResults, executingJudge, pauseMs = 0)

                if (stoppedEarly) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            runningJudgeProgress = null,
                            errorSection = JudgeErrorSection.RUN_JUDGE
                        )
                    }
                    return@launch
                }

                val evaluatedPairs = mutableListOf<AgreementPair>()
                val verdictList = mutableListOf<Verdict?>()
                val caughtList = mutableListOf<CaughtAnswer>()

                for ((index, result) in state.answeredResults.withIndex()) {
                    val q = result.case.question
                    val a = (result.reply as ExamReply.Grounded).text
                    val key = Pair(q, a)
                    val v = cachedVerdicts[key]

                    verdictList.add(v)

                    val mine = state.grades[index] == true
                    val judgePassed = v?.passed
                    evaluatedPairs.add(AgreementPair(q, mine, judgePassed))

                    if (result.verdict == GradeVerdict.PASS && v != null && !v.passed) {
                        caughtList.add(CaughtAnswer(question = q, answer = a, reason = v.reason))
                    }
                }

                val agreementRes = agreement(evaluatedPairs)
                val wordScore = state.lastRunResults.count { it.verdict == GradeVerdict.PASS }
                val withJudgeSc = judgments.count { judgment ->
                    judgment.result.verdict == GradeVerdict.PASS && when (val status = judgment.status) {
                        is JudgmentStatus.NotNeeded -> true
                        is JudgmentStatus.Judged -> status.verdict.passed
                        is JudgmentStatus.NotJudged -> false
                    }
                }
                val notJudgedCnt = judgments.count { it.status is JudgmentStatus.NotJudged }

                _uiState.update {
                    it.copy(
                        runJudgeDone = true,
                        wordCheckScore = wordScore,
                        withJudgeScore = withJudgeSc,
                        notJudgedCount = notJudgedCnt,
                        agreementResult = agreementRes,
                        judgedVerdicts = verdictList,
                        caughtAnswers = caughtList,
                        isBusy = false,
                        runningJudgeProgress = null,
                        errorSection = null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isBusy = false, runningJudgeProgress = null) }
                throw e
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        runningJudgeProgress = null,
                        errorSection = JudgeErrorSection.RUN_JUDGE
                    )
                }
            }
        }
    }
}
