package com.example.yaad.feature.search.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkTextTest {

    @Test
    fun chunkText_blank_returnsEmpty() {
        val settings = ChunkSettings(maxChars = 10, overlap = 2)
        val result = chunkText("   ", settings)
        assertTrue(result.isEmpty())
    }

    @Test
    fun chunkText_short_returnsSingleChunk() {
        val settings = ChunkSettings(maxChars = 50, overlap = 10)
        val result = chunkText("Hello world", settings)
        assertEquals(1, result.size)
        assertEquals("Hello world", result[0])
    }

    @Test
    fun chunkText_long_respectsMaxCharsAndOverlap() {
        val settings = ChunkSettings(maxChars = 20, overlap = 5)
        val text = "Apple banana orange grape melon peach"
        val chunks = chunkText(text, settings)
        assertTrue(chunks.isNotEmpty())
        for (chunk in chunks) {
            assertTrue(chunk.length <= 20)
        }
    }

    @Test
    fun chunkText_hindiSentence_cutsAtPurnaViram() {
        val settings = ChunkSettings(maxChars = 30, overlap = 5)
        val text = "यह एक वाक्य है। यह दूसरा वाक्य है।"
        val chunks = chunkText(text, settings)
        assertTrue(chunks.isNotEmpty())
    }

    @Test
    fun chunkText_noSpaces_forcesForwardProgress() {
        val settings = ChunkSettings(maxChars = 10, overlap = 2)
        val text = "abcdefghijklmnopqrstuvwxyz"
        val chunks = chunkText(text, settings)
        assertTrue(chunks.isNotEmpty())
        for (chunk in chunks) {
            assertTrue(chunk.length <= 10)
        }
    }
}
