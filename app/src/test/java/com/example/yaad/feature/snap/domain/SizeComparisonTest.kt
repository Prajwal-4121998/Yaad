package com.example.yaad.feature.snap.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeComparisonTest {

    @Test
    fun baseline_isLargestSuccessfulSize() {
        val results = listOf(
            SizeResult(384, 10, 50, 100, true, "Title", "Text", "2025-01-01", 10.0, false),
            SizeResult(1024, 30, 150, 200, true, "Title", "Text", "2025-01-01", 10.0, false),
            SizeResult(2048, 80, null, 0, false, "", "", null, null, true)
        )
        val baseline = results.baseline()
        assertEquals(1024, baseline?.maxSide)
    }

    @Test
    fun baseline_nullWhenAllFailed() {
        val results = listOf(
            SizeResult(384, 10, null, 0, false, "", "", null, null, true),
            SizeResult(1024, 30, null, 0, false, "", "", null, null, true)
        )
        assertNull(results.baseline())
    }

    @Test
    fun matches_sameFields_true() {
        val baseline = SizeResult(1024, 30, 150, 200, true, "Bill", "Text here", "2025-01-01", 50.0, false)
        val row = SizeResult(384, 10, 50, 100, true, "Bill", "Text here", "2025-01-01", 50.0, false)
        assertTrue(row.matches(baseline))
    }

    @Test
    fun matches_differentAmount_false() {
        val baseline = SizeResult(1024, 30, 150, 200, true, "Bill", "Text here", "2025-01-01", 50.0, false)
        val row = SizeResult(384, 10, 50, 100, true, "Bill", "Text here", "2025-01-01", 75.0, false)
        assertFalse(row.matches(baseline))
    }

    @Test
    fun matches_textDiffersOnlyByWhitespaceAndCase_true() {
        val baseline = SizeResult(1024, 30, 150, 200, true, " bill ", "Text   here\nline2", "2025-01-01", 50.0, false)
        val row = SizeResult(384, 10, 50, 100, true, "BILL", "Text here line2", "2025-01-01", 50.0, false)
        assertTrue(row.matches(baseline))
    }

    @Test
    fun matches_failedRow_false() {
        val baseline = SizeResult(1024, 30, 150, 200, true, "Bill", "Text here", "2025-01-01", 50.0, false)
        val row = SizeResult(384, 10, null, 0, false, "", "", null, null, true)
        assertFalse(row.matches(baseline))
    }
}
