package com.example.yaad.feature.exam.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JudgeTest {

    @Test
    fun testTheJudgeWithTraps() = runTest {
        val fakeJudge = object : Judge {
            override suspend fun judge(question: String, answer: String): Verdict? {
                val passes = !(answer.contains("gas subsidy") ||
                        answer.contains("979") ||
                        answer.contains("electricity bill amount due") ||
                        answer.contains("Hyundai service centre") ||
                        answer.contains("15000"))
                return Verdict(
                    reason = if (passes) "Good" else "Bad",
                    faithful = passes,
                    answersIt = true,
                    clear = true
                )
            }
        }

        val results = testTheJudge(fakeJudge, ExamTraps.traps, pauseMs = 0)
        assertEquals(7, results.size)
        for (res in results) {
            assertTrue("Trap should be caught correctly: ${res.trap.answer}", res.caught)
        }
    }

    @Test
    fun testJudgeNullReturnsNotJudged() = runTest {
        val nullJudge = Judge { _, _ -> null }
        val case = ExamCase("1", "Q", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val result = ExamResult(
            case = case,
            reply = ExamReply.Grounded("1840", listOf("Electricity bill"), 1),
            verdict = GradeVerdict.PASS,
            missingWords = emptyList(),
            durationMs = 10L
        )

        val judgments = judgeExam(listOf(result), nullJudge, pauseMs = 0)
        assertEquals(1, judgments.size)
        assertEquals(JudgmentStatus.NotJudged, judgments[0].status)
    }

    @Test
    fun testJudgeNotNeededWhenFailedOrRefused() = runTest {
        val judge = Judge { _, _ -> Verdict("OK", true, true, true) }
        val case = ExamCase("1", "Q", Kind.ANSWER, listOf("1840"), "Electricity bill")
        val resultRefused = ExamResult(
            case = case,
            reply = ExamReply.Refused(1),
            verdict = GradeVerdict.REFUSED_BUT_IN_NOTES,
            missingWords = emptyList(),
            durationMs = 10L
        )

        val judgments = judgeExam(listOf(resultRefused), judge, pauseMs = 0)
        assertEquals(1, judgments.size)
        assertEquals(JudgmentStatus.NotNeeded, judgments[0].status)
    }
}
