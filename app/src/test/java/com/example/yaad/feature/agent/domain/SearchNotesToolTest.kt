package com.example.yaad.feature.agent.domain

import com.example.yaad.feature.ask.domain.AskSource
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SearchNotesToolTest {

    private val sampleNote = Note(
        id = 1,
        kind = NoteKind.OTHER,
        title = "Title",
        text = "Text",
        date = null,
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    private class FakeNoteFinder(
        private val sources: List<AskSource>
    ) : NoteFinder {
        override suspend fun find(query: String): FoundNotes {
            return FoundNotes(sources)
        }
    }

    @Test
    fun emptyResultsReturnsNoMatchingNotes() = runTest {
        val finder = FakeNoteFinder(emptyList())
        val tool = SearchNotesTool(finder)
        val result = tool.run(mapOf("query" to JsonPrimitive("nonexistent")))
        assertEquals(0, result.sentCount)
        assertEquals(ToolOutcome.Done, result.outcome)
        assertEquals("No matching notes.", result.json["message"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun resultsReturnsCountAndSentCount() = runTest {
        val sources = listOf(
            AskSource(1, sampleNote, "Source 1"),
            AskSource(2, sampleNote, "Source 2")
        )
        val finder = FakeNoteFinder(sources)
        val tool = SearchNotesTool(finder)
        val result = tool.run(mapOf("query" to JsonPrimitive("query")))
        assertEquals(2, result.sentCount)
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun capsAtFiveResults() = runTest {
        val sources = (1..7).map { AskSource(it, sampleNote, "Source $it") }
        val finder = FakeNoteFinder(sources)
        val tool = SearchNotesTool(finder)
        val result = tool.run(mapOf("query" to JsonPrimitive("query")))
        assertEquals(5, result.sentCount)
    }
}
