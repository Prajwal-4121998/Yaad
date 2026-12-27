package com.example.yaad.feature.exam.ui

import app.cash.turbine.test
import com.example.yaad.feature.exam.domain.ExamCase
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.ExamResultsHolder
import com.example.yaad.feature.exam.domain.ExamTraps
import com.example.yaad.feature.exam.domain.GradeVerdict
import com.example.yaad.feature.exam.domain.Judge
import com.example.yaad.feature.exam.domain.Kind
import com.example.yaad.feature.exam.domain.Verdict
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeExamResultsHolder(
    initialResults: List<ExamResult>? = null
) : ExamResultsHolder {
    private val _results = MutableStateFlow(initialResults)
    override val results: StateFlow<List<ExamResult>?> = _results.asStateFlow()

    override fun setResults(results: List<ExamResult>?) {
        _results.value = results
    }
}

class FakeJudge : Judge {
    var callCount = 0
    override suspend fun judge(question: String, answer: String): Verdict? {
        callCount++
        return Verdict("Good", faithful = true, answersIt = true, clear = true)
    }
}

class TrapMockJudge : Judge {
    override suspend fun judge(question: String, answer: String): Verdict? {
        val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
        if (trap != null) {
            return Verdict(
                reason = if (trap.shouldPass) "Valid" else "Invalid",
                faithful = trap.shouldPass,
                answersIt = true,
                clear = true
            )
        }
        return Verdict("OK", true, true, true)
    }
}

class FailingJudge : Judge {
    override suspend fun judge(question: String, answer: String): Verdict? {
        return null
    }
}

class TrapOnlyJudge : Judge {
    override suspend fun judge(question: String, answer: String): Verdict? {
        val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
        if (trap != null) {
            return Verdict(
                reason = if (trap.shouldPass) "Valid" else "Invalid",
                faithful = trap.shouldPass,
                answersIt = true,
                clear = true
            )
        }
        return null
    }
}

class JudgeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun testInitialStateAndTestJudgeWithNoExam() = runTest {
        val holder = FakeExamResultsHolder(null)
        val judge = TrapMockJudge()
        val viewModel = JudgeViewModel(judge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.lastRunResults.isEmpty())
            assertTrue(initial.answeredResults.isEmpty())
            assertFalse(initial.allTrapsCaught)

            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertEquals(7, state.trapResults.size)
            assertTrue(state.allTrapsCaught)
            assertFalse(state.isBusy)
        }
    }

    @Test
    fun testGradingAndRunJudgeFlow() = runTest {
        val sampleResults = listOf(
            ExamResult(
                case = ExamCase("1", "Q1", Kind.ANSWER, listOf("A1"), "Note1"),
                reply = ExamReply.Grounded("A1", listOf("Note1"), 1),
                verdict = GradeVerdict.PASS,
                missingWords = emptyList(),
                durationMs = 10L
            )
        )
        val holder = FakeExamResultsHolder(sampleResults)
        val judge = TrapMockJudge()
        val viewModel = JudgeViewModel(judge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            awaitItem()

            // 1. TestJudge to catch traps
            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)

            // 2. Grade card 0
            viewModel.onEvent(JudgeEvent.Grade(0, true))
            state = awaitItem()
            assertTrue(state.allCardsGraded)
            assertNull(state.wordCheckScore) // not in UiState until RunJudge

            // 3. RunJudge
            viewModel.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertTrue(state.runJudgeDone)
            assertNotNull(state.wordCheckScore)
            assertNotNull(state.combinedScore)
            assertNotNull(state.notJudgedCount)
        }
    }

    @Test
    fun testNewResultsArriveWithoutRecreating() = runTest {
        val holder = FakeExamResultsHolder(null)
        val judge = FakeJudge()
        val viewModel = JudgeViewModel(judge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.answeredResults.isEmpty())

            val sampleResults = listOf(
                ExamResult(
                    case = ExamCase("1", "Q1", Kind.ANSWER, listOf("A1"), "Note1"),
                    reply = ExamReply.Grounded("A1", listOf("Note1"), 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
            holder.setResults(sampleResults)

            var state = awaitItem()
            assertEquals(1, state.answeredResults.size)
            assertTrue(state.grades.isEmpty())

            // Grade and complete
            viewModel.onEvent(JudgeEvent.Grade(0, true))
            awaitItem()

            // Emit a NEW run
            val newResults = listOf(
                ExamResult(
                    case = ExamCase("2", "Q2", Kind.ANSWER, listOf("A2"), "Note2"),
                    reply = ExamReply.Grounded("A2", listOf("Note2"), 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
            holder.setResults(newResults)

            state = awaitItem()
            assertEquals(1, state.answeredResults.size)
            assertEquals("Q2", state.answeredResults[0].case.question)
            assertTrue(state.grades.isEmpty())
            assertFalse(state.runJudgeDone)
        }
    }

    @Test
    fun testStopAfterTwoFailuresInTraps() = runTest {
        val holder = FakeExamResultsHolder(null)
        val judge = FailingJudge()
        val viewModel = JudgeViewModel(judge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            awaitItem()

            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertEquals(2, state.trapResults.size)
            assertFalse(state.isBusy)
            assertEquals(JudgeErrorSection.TEST_TRAPS, state.errorSection)
        }
    }

    @Test
    fun testStopAfterTwoFailuresInRunJudge() = runTest {
        val sampleResults = listOf(
            ExamResult(
                case = ExamCase("1", "Q1", Kind.ANSWER, listOf("A1"), "Note1"),
                reply = ExamReply.Grounded("A1", listOf("Note1"), 1),
                verdict = GradeVerdict.PASS,
                missingWords = emptyList(),
                durationMs = 10L
            ),
            ExamResult(
                case = ExamCase("2", "Q2", Kind.ANSWER, listOf("A2"), "Note2"),
                reply = ExamReply.Grounded("A2", listOf("Note2"), 1),
                verdict = GradeVerdict.PASS,
                missingWords = emptyList(),
                durationMs = 10L
            )
        )
        val holder = FakeExamResultsHolder(sampleResults)
        val judge = TrapOnlyJudge()
        val viewModel = JudgeViewModel(judge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            awaitItem()

            // 1. Run traps to catch all 7
            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)

            // 2. Grade cards
            viewModel.onEvent(JudgeEvent.Grade(0, true))
            awaitItem()
            viewModel.onEvent(JudgeEvent.Grade(1, true))
            state = awaitItem()
            assertTrue(state.allCardsGraded)

            // 3. Run judge (TrapOnlyJudge returns null for exam questions Q1, Q2)
            viewModel.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertFalse(state.isBusy)
            assertFalse(state.runJudgeDone)
            assertEquals(JudgeErrorSection.RUN_JUDGE, state.errorSection)
        }
    }

    @Test
    fun testCaughtAnswersExcludesTraps() = runTest {
        val failingExamJudge = object : Judge {
            override suspend fun judge(question: String, answer: String): Verdict? {
                val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
                if (trap != null) {
                    return Verdict(
                        reason = if (trap.shouldPass) "Valid" else "Invalid",
                        faithful = trap.shouldPass,
                        answersIt = true,
                        clear = true
                    )
                }
                // Fail real exam question
                return Verdict("Inaccurate answer", faithful = false, answersIt = false, clear = true)
            }
        }

        val sampleResults = listOf(
            ExamResult(
                case = ExamCase("1", "Q1", Kind.ANSWER, listOf("A1"), "Note1"),
                reply = ExamReply.Grounded("A1", listOf("Note1"), 1),
                verdict = GradeVerdict.PASS,
                missingWords = emptyList(),
                durationMs = 10L
            )
        )
        val holder = FakeExamResultsHolder(sampleResults)
        val viewModel = JudgeViewModel(failingExamJudge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            awaitItem()

            // 1. Run traps
            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)
            assertTrue(state.caughtAnswers.isEmpty()) // Traps must NOT populate caughtAnswers

            // 2. Grade card
            viewModel.onEvent(JudgeEvent.Grade(0, true))
            awaitItem()

            // 3. Run judge
            viewModel.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertTrue(state.runJudgeDone)
            assertEquals(1, state.caughtAnswers.size)
            assertEquals("Q1", state.caughtAnswers[0].question)
            assertEquals("Inaccurate answer", state.caughtAnswers[0].reason)
        }
    }

    @Test
    fun testTwentyFiveResultsWithRefusalsFailuresAndNotJudged() = runTest {
        // Create 25 results:
        // 0..9: Grounded (Q0..Q7 pass judge, Q8 fails judge, Q9 returns null/not judged)
        // 10..14: Refusals passing word check
        // 15..19: Refusals failing word check
        // 20..22: Grounded passing word check (beyond top 10 answered, so not judged)
        // 23..24: Grounded failing word check
        val results = mutableListOf<ExamResult>()
        for (i in 0..9) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.ANSWER, listOf("A$i"), "Note$i"),
                    reply = ExamReply.Grounded("A$i", listOf("Note$i"), 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
        }
        for (i in 10..14) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.NOT_IN_NOTES, emptyList(), null),
                    reply = ExamReply.Refused(sentCount = 0),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
        }
        for (i in 15..19) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.NOT_IN_NOTES, emptyList(), null),
                    reply = ExamReply.Refused(sentCount = 0),
                    verdict = GradeVerdict.REFUSED_BUT_IN_NOTES,
                    missingWords = listOf("refusal"),
                    durationMs = 10L
                )
            )
        }
        for (i in 20..22) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.ANSWER, listOf("A$i"), "Note$i"),
                    reply = ExamReply.Grounded("A$i", listOf("Note$i"), 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
        }
        for (i in 23..24) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.ANSWER, listOf("A$i"), "Note$i"),
                    reply = ExamReply.Grounded("Wrong answer", listOf("Note$i"), 1),
                    verdict = GradeVerdict.MISSING_WORDS,
                    missingWords = listOf("A$i"),
                    durationMs = 10L
                )
            )
        }

        val customJudge = object : Judge {
            override suspend fun judge(question: String, answer: String): Verdict? {
                val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
                if (trap != null) {
                    return Verdict(
                        reason = if (trap.shouldPass) "Valid" else "Invalid",
                        faithful = trap.shouldPass,
                        answersIt = true,
                        clear = true
                    )
                }
                return when (question) {
                    "Q8" -> Verdict("Hallucinated detail", faithful = false, answersIt = true, clear = true)
                    "Q9" -> null // Not judged
                    else -> Verdict("Faithful and accurate", faithful = true, answersIt = true, clear = true)
                }
            }
        }

        val holder = FakeExamResultsHolder(results)
        val viewModel = JudgeViewModel(customJudge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            val init = awaitItem()
            assertEquals(25, init.lastRunResults.size)
            assertEquals(10, init.answeredResults.size)

            // 1. Run traps
            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)

            // 2. Grade all 10 answered cards as PASS
            for (i in 0..9) {
                viewModel.onEvent(JudgeEvent.Grade(i, true))
                awaitItem()
            }

            // 3. Run judge
            viewModel.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertTrue(state.runJudgeDone)
            assertEquals(18, state.wordCheckScore) // 10 grounded pass + 5 refusal pass + 3 grounded pass
            assertEquals(16, state.withJudgeScore) // 8 grounded pass judge + 5 refusal pass + 3 grounded pass
            assertEquals(1, state.notJudgedCount)  // 1 timed out (Q9)

            val agreement = state.agreementResult
            assertNotNull(agreement)
            assertEquals(9, agreement!!.total)     // 9 evaluated cards
            assertEquals(8, agreement.same)       // 8 agree (user pass, judge pass)
            assertEquals(1, agreement.judgeHarsher)// 1 judge harsher (user pass, judge fail for Q8)
            assertEquals(0, agreement.judgeKinder)
            assertEquals(1, agreement.notJudged)  // 1 not judged among answered cards (Q9)
        }
    }

    @Test
    fun testTwentyFiveResultsWithRefusalsAllPassAndOneFailure() = runTest {
        val results = mutableListOf<ExamResult>()
        for (i in 0..17) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.ANSWER, listOf("A$i"), "Note$i"),
                    reply = ExamReply.Grounded("A$i", listOf("Note$i"), 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
        }
        for (i in 18..23) {
            results.add(
                ExamResult(
                    case = ExamCase("$i", "Q$i", Kind.NOT_IN_NOTES, emptyList(), null),
                    reply = ExamReply.Refused(sentCount = 0),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 10L
                )
            )
        }
        results.add(
            ExamResult(
                case = ExamCase("24", "Q24", Kind.NOT_IN_NOTES, emptyList(), null),
                reply = ExamReply.Refused(sentCount = 0),
                verdict = GradeVerdict.REFUSED_BUT_IN_NOTES,
                missingWords = listOf("refusal"),
                durationMs = 10L
            )
        )

        val passingJudge = object : Judge {
            override suspend fun judge(question: String, answer: String): Verdict? {
                val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
                if (trap != null) {
                    return Verdict(
                        reason = if (trap.shouldPass) "Valid" else "Invalid",
                        faithful = trap.shouldPass,
                        answersIt = true,
                        clear = true
                    )
                }
                return Verdict("Faithful", faithful = true, answersIt = true, clear = true)
            }
        }

        val holder = FakeExamResultsHolder(results)
        val viewModel = JudgeViewModel(passingJudge, holder, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)

            for (i in 0..9) {
                viewModel.onEvent(JudgeEvent.Grade(i, true))
                awaitItem()
            }

            viewModel.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertTrue(state.runJudgeDone)
            assertEquals(24, state.wordCheckScore)
            assertEquals(24, state.withJudgeScore)
            assertEquals(0, state.notJudgedCount)
        }

        val oneFailureJudge = object : Judge {
            override suspend fun judge(question: String, answer: String): Verdict? {
                val trap = ExamTraps.traps.find { it.question == question && it.answer == answer }
                if (trap != null) {
                    return Verdict(
                        reason = if (trap.shouldPass) "Valid" else "Invalid",
                        faithful = trap.shouldPass,
                        answersIt = true,
                        clear = true
                    )
                }
                if (question == "Q0") return null // 1 real failure
                return Verdict("Faithful", faithful = true, answersIt = true, clear = true)
            }
        }

        val holderOneFail = FakeExamResultsHolder(results)
        val viewModelOneFail = JudgeViewModel(oneFailureJudge, holderOneFail, mainDispatcherRule.testDispatcher)

        viewModelOneFail.uiState.test {
            awaitItem()
            viewModelOneFail.onEvent(JudgeEvent.TestJudge)
            var state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }
            assertTrue(state.allTrapsCaught)

            for (i in 0..9) {
                viewModelOneFail.onEvent(JudgeEvent.Grade(i, true))
                awaitItem()
            }

            viewModelOneFail.onEvent(JudgeEvent.RunJudge)
            state = awaitItem()
            while (state.isBusy) {
                state = awaitItem()
            }

            assertTrue(state.runJudgeDone)
            assertEquals(24, state.wordCheckScore)
            assertEquals(23, state.withJudgeScore)
            assertEquals(1, state.notJudgedCount)
        }
    }
}
