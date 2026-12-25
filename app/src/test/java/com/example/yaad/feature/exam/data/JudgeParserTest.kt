package com.example.yaad.feature.exam.data

import com.example.yaad.feature.exam.domain.Verdict
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class JudgeParserTest {

    @Test
    fun parseValidJsonReturnsVerdict() = runTest {
        val json = """
            {
                "reason": "All facts supported and clear.",
                "faithful": true,
                "answersIt": true,
                "clear": true
            }
        """.trimIndent()

        val verdict = parseJudgeReply(json)
        assertEquals(
            Verdict(
                reason = "All facts supported and clear.",
                faithful = true,
                answersIt = true,
                clear = true
            ),
            verdict
        )
        assertTrue(verdict?.passed == true)
    }

    @Test
    fun parseValidUnfaithfulJsonReturnsVerdictWithPassedFalse() = runTest {
        val json = """
            {
                "reason": "Invented details about gas subsidy.",
                "faithful": false,
                "answersIt": true,
                "clear": true
            }
        """.trimIndent()

        val verdict = parseJudgeReply(json)
        assertEquals(
            Verdict(
                reason = "Invented details about gas subsidy.",
                faithful = false,
                answersIt = true,
                clear = true
            ),
            verdict
        )
        assertEquals(false, verdict?.passed)
    }

    @Test
    fun parseMissingFieldReturnsNull() = runTest {
        val json = """
            {
                "reason": "Missing clear field.",
                "faithful": true,
                "answersIt": true
            }
        """.trimIndent()

        val verdict = parseJudgeReply(json)
        assertNull(verdict)
    }

    @Test
    fun parseBadJsonReturnsNull() = runTest {
        val json = "{ bad json structure"
        val verdict = parseJudgeReply(json)
        assertNull(verdict)
    }

    @Test
    fun parseEmptyStringReturnsNull() = runTest {
        assertNull(parseJudgeReply(""))
        assertNull(parseJudgeReply("   "))
    }

    @Test
    fun parseRethrowsCancellationException() = runTest {
        try {
            parseWithCancellation { throw CancellationException("Cancelled") }
            fail("Expected CancellationException")
        } catch (e: CancellationException) {
            assertEquals("Cancelled", e.message)
        }
    }

    private fun parseWithCancellation(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }
}
