package com.example.yaad.feature.ask.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskReplyParserTest {

    @Test
    fun goodJsonParsesCorrectly() {
        val json = """
            {
              "found": true,
              "answer": "The meeting is at 3 PM.",
              "citations": [
                {
                  "source": 1,
                  "quote": "meeting at 3 PM"
                }
              ]
            }
        """.trimIndent()

        val reply = parseAskReply(json)

        assertTrue(reply.found)
        assertEquals("The meeting is at 3 PM.", reply.answer)
        assertEquals(1, reply.citations.size)
        assertEquals(1, reply.citations[0].sourceNumber)
        assertEquals("meeting at 3 PM", reply.citations[0].quote)
    }

    @Test
    fun badJsonReturnsFoundFalse() {
        val badJson = "{ invalid json content }"

        val reply = parseAskReply(badJson)

        assertFalse(reply.found)
        assertEquals("", reply.answer)
        assertTrue(reply.citations.isEmpty())
    }

    @Test
    fun missingFieldsHandledWithDefaults() {
        val partialJson = """
            {
              "found": true
            }
        """.trimIndent()

        val reply = parseAskReply(partialJson)

        assertTrue(reply.found)
        assertEquals("", reply.answer)
        assertTrue(reply.citations.isEmpty())
    }
}
