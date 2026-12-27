package com.example.yaad.feature.agent.domain

import com.example.yaad.feature.ask.domain.AskSource
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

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

    private val fixedClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun emptyResultsReturnsNoMatchingNotes() = runTest {
        val finder = FakeNoteFinder(emptyList())
        val tool = SearchNotesTool(finder, fixedClock)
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
        val tool = SearchNotesTool(finder, fixedClock)
        val result = tool.run(mapOf("query" to JsonPrimitive("query")))
        assertEquals(2, result.sentCount)
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun capsAtFiveResults() = runTest {
        val sources = (1..7).map { AskSource(it, sampleNote, "Source $it") }
        val finder = FakeNoteFinder(sources)
        val tool = SearchNotesTool(finder, fixedClock)
        val result = tool.run(mapOf("query" to JsonPrimitive("query")))
        assertEquals(5, result.sentCount)
    }

    @Test
    fun datesAppearsWhenDueDateExistsAndAbsentWhenNone() = runTest {
        val noteWithDate = sampleNote.copy(text = "Due date 31-12-2026")
        val noteWithoutDate = sampleNote.copy(text = "Plain text")
        val sources = listOf(
            AskSource(1, noteWithDate, "Source 1"),
            AskSource(2, noteWithoutDate, "Source 2")
        )
        val finder = FakeNoteFinder(sources)
        val tool = SearchNotesTool(finder, fixedClock)
        val result = tool.run(mapOf("query" to JsonPrimitive("query")))

        val hits = result.json["hits"] as JsonArray
        val hit1 = hits[0] as JsonObject
        val dates1 = hit1["dates"] as JsonArray
        val dateObj = dates1[0] as JsonObject
        assertEquals("2026-12-31", (dateObj["date"] as JsonPrimitive).content)
        assertEquals("2026-12-30", (dateObj["oneDayBefore"] as JsonPrimitive).content)
        assertEquals("due", (dateObj["kind"] as JsonPrimitive).content)

        val hit2 = hits[1] as JsonObject
        assertNull(hit2["dates"])
    }
}
