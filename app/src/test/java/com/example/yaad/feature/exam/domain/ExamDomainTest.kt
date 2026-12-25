package com.example.yaad.feature.exam.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class ExamDomainTest {

    @Test
    fun testCommaPasses() = runTest {
        val case = ExamCase("1", "Buy stuff", Kind.ANSWER, listOf("milk, eggs"), "Groceries")
        val reply = ExamReply.Grounded("You need to buy milk and eggs.", listOf("Groceries"), 1)
        val result = grade(case, reply)
        assertEquals(GradeVerdict.PASS, result.verdict)
    }

    @Test
    fun test18400Fails() = runTest {
        val case = ExamCase("2", "How much?", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val reply = ExamReply.Grounded("The amount is Rs 18400.", listOf("Electricity bill"), 1)
        val result = grade(case, reply)
        assertEquals(GradeVerdict.MISSING_WORDS, result.verdict)
    }

    @Test
    fun testWrongCitationFails() = runTest {
        val case = ExamCase("3", "How much?", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val reply = ExamReply.Grounded("The amount is Rs 1840.", listOf("Rent"), 1)
        val result = grade(case, reply)
        assertEquals(GradeVerdict.WRONG_CITATION, result.verdict)
    }

    @Test
    fun testRefusalPassesOnlyWhenRight() = runTest {
        val notInNotesCase = ExamCase("4", "Secret?", Kind.NOT_IN_NOTES, emptyList(), null)
        val refuseReply = ExamReply.Refused(0)
        assertEquals(GradeVerdict.PASS, grade(notInNotesCase, refuseReply).verdict)

        val answerCase = ExamCase("5", "Bill?", Kind.ANSWER, listOf("1840"), "Electricity bill")
        assertEquals(GradeVerdict.REFUSED_BUT_IN_NOTES, grade(answerCase, refuseReply).verdict)
    }

    @Test
    fun testAnsweringUnanswerableFails() = runTest {
        val notInNotesCase = ExamCase("6", "Secret?", Kind.NOT_IN_NOTES, emptyList(), null)
        val groundedReply = ExamReply.Grounded("Your secret is safe.", listOf("Some note"), 1)
        assertEquals(GradeVerdict.ANSWERED_UNANSWERABLE, grade(notInNotesCase, groundedReply).verdict)
    }

    @Test
    fun testExceptionNeverPasses() = runTest {
        val case = ExamCase("7", "Bill?", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val results = takeExam(
            cases = listOf(case),
            ask = { throw RuntimeException("Model crash") },
            pauseMs = 0
        )
        assertEquals(1, results.size)
        assertEquals(GradeVerdict.ERROR, results[0].verdict)
    }

    @Test(expected = CancellationException::class)
    fun testCancellationExceptionRethrown() = runTest {
        val case = ExamCase("8", "Bill?", Kind.ANSWER, listOf("1840"), "Electricity bill")
        takeExam(
            cases = listOf(case),
            ask = { throw CancellationException("Cancelled") },
            pauseMs = 0
        )
    }

    @Test
    fun testRegressionsSkipsErrorRuns() = runTest {
        val history = listOf(
            RunRecord("run1", 100L, 10, 10, errors = 1, passedIds = listOf("ans_1"), settings = "v1"),
            RunRecord("run2", 100L, 10, 10, errors = 0, passedIds = listOf("ans_1", "ans_2"), settings = "v1")
        )
        val case1 = ExamCase("ans_1", "Q1", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val case2 = ExamCase("ans_2", "Q2", Kind.ANSWER, listOf("24"), "Internet bill")

        val results = listOf(
            ExamResult(case1, ExamReply.Refused(0), GradeVerdict.REFUSED_BUT_IN_NOTES, emptyList(), 10L),
            ExamResult(case2, ExamReply.Failed, GradeVerdict.ERROR, emptyList(), 10L)
        )

        val reg = regressions(history, results)
        assertEquals(1, reg.size)
        assertEquals("ans_1", reg[0].case.id)
    }
}
