package com.example.yaad.feature.agent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskTitlesTest {

    @Test
    fun testCaseNormalization() {
        val norm1 = TaskTitles.normalize("Pay Electricity Bill")
        val norm2 = TaskTitles.normalize("pay electricity bill")
        assertEquals(norm1, norm2)
    }

    @Test
    fun testExtraSpaces() {
        val norm = TaskTitles.normalize("  Pay   electricity   bill  ")
        assertEquals("pay electricity bill", norm)
    }

    @Test
    fun testPunctuation() {
        val norm = TaskTitles.normalize("Pay electricity bill!")
        assertEquals("pay electricity bill", norm)
    }

    @Test
    fun testFullWidthLetters() {
        val norm = TaskTitles.normalize("Ｐａｙ ｅｌｅｃｔｒｉｃｉｔｙ ｂｉｌｌ")
        assertEquals("pay electricity bill", norm)
    }

    @Test
    fun testDevanagariNonEmptyTokens() {
        val tokens = TaskTitles.tokens("बिजली का बिल भरो")
        assertTrue(tokens.isNotEmpty())
    }

    @Test
    fun testOnlyNoiseWordsEmptyTokens() {
        val tokens = TaskTitles.tokens("to for me please")
        assertTrue(tokens.isEmpty())
    }
}
