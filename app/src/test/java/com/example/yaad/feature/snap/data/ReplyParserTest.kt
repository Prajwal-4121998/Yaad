package com.example.yaad.feature.snap.data

import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ReplyParserTest {

    @Test
    fun parse_fullReply_mapsAllFields() {
        val json = """
            {
              "readable": true,
              "kind": "bill",
              "title": "Utility Bill",
              "text": "Electric bill total $75.00",
              "date": "2026-03-01",
              "amount": 75.0,
              "todos": ["Pay by Friday"],
              "unsure": ["account number"]
            }
        """.trimIndent()

        val result = parseReply(json)

        assertTrue(result.readable)
        assertEquals("bill", result.kind)
        assertEquals("Utility Bill", result.title)
        assertEquals("Electric bill total $75.00", result.text)
        assertEquals("2026-03-01", result.date)
        assertEquals(75.0, result.amount!!, 0.001)
        assertEquals(listOf("Pay by Friday"), result.todos)
        assertEquals(listOf("account number"), result.unsure)
    }

    @Test
    fun parse_nullDate_isNull() {
        val json = """{"readable": true, "date": null}"""
        val result = parseReply(json)
        assertNull(result.date)
    }

    @Test
    fun parse_nullAmount_isNull() {
        val json = """{"readable": true, "amount": null}"""
        val result = parseReply(json)
        assertNull(result.amount)
    }

    @Test
    fun parse_missingDateKey_isNull() {
        val json = """{"readable": true}"""
        val result = parseReply(json)
        assertNull(result.date)
    }

    @Test
    fun parse_emptyTodos_isEmptyList() {
        val json = """{"readable": true, "todos": []}"""
        val result = parseReply(json)
        assertTrue(result.todos.isEmpty())
    }

    @Test
    fun parse_unknownExtraKey_isIgnored() {
        val json = """{"readable": true, "unknownKey": "foo", "extraNumber": 42}"""
        val result = parseReply(json)
        assertTrue(result.readable)
    }

    @Test
    fun parse_invalidJson_throwsUnknownFailure() {
        try {
            parseReply("invalid json string")
            fail("Expected PhotoReadException")
        } catch (e: PhotoReadException) {
            assertEquals(PhotoReadFailure.UNKNOWN, e.reason)
        }
    }

    @Test
    fun parse_emptyString_throwsUnknownFailure() {
        try {
            parseReply("")
            fail("Expected PhotoReadException")
        } catch (e: PhotoReadException) {
            assertEquals(PhotoReadFailure.UNKNOWN, e.reason)
        }
    }
}
