package com.example.yaad.feature.exam.ui

import app.cash.turbine.test
import com.example.yaad.feature.exam.domain.ExamCases
import com.example.yaad.feature.exam.domain.ExamHistory
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamRunner
import com.example.yaad.feature.exam.domain.RunRecord
import com.example.yaad.testutil.MainDispatcherRule
import com.example.yaad.testutil.TestClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.TimeSource

class FakeExamRunner(
    private val shouldCrash: Boolean = false,
    private val delayMs: Long = 0L,
    private val customAsk: suspend (String) -> ExamReply = { _ -> ExamReply.Refused(0) }
) : ExamRunner {
    override val settings: String = "test-settings"
    var calls = 0

    override suspend fun <T> withNotebook(
        block: suspend (ask: suspend (String) -> ExamReply) -> T
    ): T {
        calls++
        if (shouldCrash) {
            throw RuntimeException("Exam crashed")
        }
        if (delayMs > 0) {
            delay(delayMs)
        }
        return block(customAsk)
    }
}

class FakeExamHistory(
    initialRecords: List<RunRecord> = emptyList()
) : ExamHistory {
    private val records = mutableListOf<RunRecord>().apply { addAll(initialRecords) }

    override suspend fun load(): List<RunRecord> = records.toList()

    override suspend fun append(record: RunRecord) {
        records.add(record)
    }
}

class ExamViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun testProgressAndReport() = runTest {
        val runner = FakeExamRunner(customAsk = { _ ->
            ExamReply.Grounded("1840", listOf("Electricity bill"), 1)
        })
        val history = FakeExamHistory()
        val viewModel = ExamViewModel(
            examRunner = runner,
            examHistory = history,
            examResultsHolder = FakeExamResultsHolder(),
            clock = TestClock.clock,
            timeSource = TimeSource.Monotonic,
            ioDispatcher = mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals("", initial.label)

            viewModel.onEvent(ExamEvent.RunTapped)

            var state = awaitItem()
            while (state.report == null) {
                state = awaitItem()
            }

            assertNotNull(state.report)
            assertEquals("run", state.report?.label)
            assertNull(state.progress)
            assertNull(state.problem)
            assertEquals(1, history.load().size)
        }
    }

    @Test
    fun testSecondTapIgnored() = runTest {
        val runner = FakeExamRunner(delayMs = 500L, customAsk = { ExamReply.Refused(0) })
        val history = FakeExamHistory()
        val viewModel = ExamViewModel(
            examRunner = runner,
            examHistory = history,
            examResultsHolder = FakeExamResultsHolder(),
            clock = TestClock.clock,
            timeSource = TimeSource.Monotonic,
            ioDispatcher = mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            assertEquals("", awaitItem().label)

            viewModel.onEvent(ExamEvent.RunTapped)
            val state1 = awaitItem()
            assertNotNull(state1.progress)

            viewModel.onEvent(ExamEvent.RunTapped)

            var state = awaitItem()
            while (state.report == null) {
                state = awaitItem()
            }

            assertEquals(1, runner.calls)
        }
    }

    @Test
    fun testRegressionsComparedWithEarlierRun() = runTest {
        val earlierRecord = RunRecord(
            label = "baseline",
            time = 1000L,
            score = 1,
            total = 25,
            errors = 0,
            passedIds = listOf("ans_1"),
            settings = "test-settings"
        )
        val history = FakeExamHistory(listOf(earlierRecord))

        val runner = FakeExamRunner(customAsk = { question ->
            if (question == ExamCases.cases.first().question) {
                ExamReply.Refused(0)
            } else {
                ExamReply.Refused(0)
            }
        })

        val viewModel = ExamViewModel(
            examRunner = runner,
            examHistory = history,
            examResultsHolder = FakeExamResultsHolder(),
            clock = TestClock.clock,
            timeSource = TimeSource.Monotonic,
            ioDispatcher = mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            awaitItem()

            viewModel.onEvent(ExamEvent.RunTapped)

            var state = awaitItem()
            while (state.report == null) {
                state = awaitItem()
            }

            assertTrue(state.regressionList.any { it.case.id == "ans_1" })
        }
    }

    @Test
    fun testCrashShowsProblemAndSavesNothing() = runTest {
        val runner = FakeExamRunner(shouldCrash = true)
        val history = FakeExamHistory()
        val viewModel = ExamViewModel(
            examRunner = runner,
            examHistory = history,
            examResultsHolder = FakeExamResultsHolder(),
            clock = TestClock.clock,
            timeSource = TimeSource.Monotonic,
            ioDispatcher = mainDispatcherRule.testDispatcher
        )

        viewModel.uiState.test {
            awaitItem()

            viewModel.onEvent(ExamEvent.RunTapped)

            var state = awaitItem()
            while (state.problem == null) {
                state = awaitItem()
            }

            assertEquals(ExamProblem.CRASH, state.problem)
            assertNull(state.progress)
            assertNull(state.report)
            assertTrue(history.load().isEmpty())
        }
    }
}
