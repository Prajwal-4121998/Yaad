package com.example.yaad.feature.search.domain

import com.example.yaad.core.common.MonotonicTimeSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluateSearchTest {

    private class FakeTimeSource(var time: Long = 0L) : MonotonicTimeSource {
        override fun nanoTime(): Long = time
    }

    @Test
    fun evaluateSearch_countsNotesNotChunks_and_warmsUpWithoutCounting() = runTest {
        val timeSource = FakeTimeSource(0L)
        val evaluate = EvaluateSearch(timeSource)

        val probes = listOf(
            Probe("query1", 1L),
            Probe("query2", 2L)
        )

        var searchCalls = 0
        val search: suspend (String, SearchMode) -> List<NoteHit> = { query, _ ->
            searchCalls++
            if (query == "query1") {
                listOf(
                    NoteHit(1L, "chunk1", 0.9f, 2),
                    NoteHit(1L, "chunk2", 0.8f, 1)
                )
            } else {
                listOf(
                    NoteHit(3L, "chunk3", 0.5f, 1)
                )
            }
        }

        timeSource.time = 0L
        val results = evaluate(probes, search)

        // 3 modes (WORDS, MEANING, BOTH). Each mode has 1 warm-up + 2 probe calls = 3 calls each. Total 9.
        assertEquals(9, searchCalls)

        val wordResult = results[SearchMode.WORDS]!!
        assertEquals(2, wordResult.total)
        assertEquals(1, wordResult.foundCount)
        assertEquals(0.5f, wordResult.recallAt5)
        assertEquals(1, wordResult.failures.size)
        assertEquals("query2", wordResult.failures[0].question)
        assertEquals(2L, wordResult.failures[0].expectedNoteId)
    }

    @Test
    fun evaluateSearch_emptyProbes_noDivisionByZero() = runTest {
        val timeSource = FakeTimeSource(0L)
        val evaluate = EvaluateSearch(timeSource)
        val results = evaluate(emptyList()) { _, _ -> emptyList() }

        for ((_, res) in results) {
            assertEquals(0, res.total)
            assertEquals(0, res.foundCount)
            assertEquals(0f, res.recallAt5)
            assertEquals(0.0, res.averageMillis, 0.001)
            assertTrue(res.failures.isEmpty())
        }
    }

    @Test
    fun evaluateSearch_averageTimeWithFakeClock() = runTest {
        val timeSource = FakeTimeSource(0L)
        val evaluate = EvaluateSearch(timeSource)
        val probes = listOf(Probe("q1", 1L))

        val search: suspend (String, SearchMode) -> List<NoteHit> = { query, _ ->
            if (query != "warmup") {
                timeSource.time += 2_000_000L // 2 ms per call
            }
            listOf(NoteHit(1L, "text", 1f, 1))
        }

        val results = evaluate(probes, search)
        val res = results[SearchMode.WORDS]!!
        assertEquals(1, res.total)
        assertEquals(1, res.foundCount)
        assertEquals(2.0, res.averageMillis, 0.001)
    }
}
