package com.example.yaad.feature.agent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NoteDateExtractorTest {

    @Test
    fun extractsDueDateHyphen() {
        val results = NoteDateExtractor.extract("Due Date: 31-12-2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(DateKind.Due, results[0].kind)
        assertEquals(false, results[0].ambiguous)
        assertEquals(false, results[0].yearInferred)
    }

    @Test
    fun extractsDueDateSlash() {
        val results = NoteDateExtractor.extract("DUE DATE 31/12/2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(DateKind.Due, results[0].kind)
    }

    @Test
    fun extractsDotDate() {
        val results = NoteDateExtractor.extract("31.12.2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(DateKind.Other, results[0].kind)
    }

    @Test
    fun extractsDayMonthYearWord() {
        val results = NoteDateExtractor.extract("31 Dec 2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
    }

    @Test
    fun extractsMonthDayCommaYear() {
        val results = NoteDateExtractor.extract("Dec 31, 2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
    }

    @Test
    fun extractsHyphenDecYearTwoDigit() {
        val results = NoteDateExtractor.extract("31-DEC-26", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(false, results[0].yearInferred)
    }

    @Test
    fun extractsIsoDate() {
        val results = NoteDateExtractor.extract("2026-12-31", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
    }

    @Test
    fun extractsSpacedDate() {
        val results = NoteDateExtractor.extract("Due 31 - 12 - 2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(DateKind.Due, results[0].kind)
    }

    @Test
    fun extractsYearInferredBeforeToday() {
        val results = NoteDateExtractor.extract("Pay by 31 Dec", LocalDate.of(2026, 12, 27))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertTrue(results[0].yearInferred)
    }

    @Test
    fun extractsYearInferredAfterToday() {
        val results = NoteDateExtractor.extract("Pay by 31 Dec", LocalDate.of(2027, 1, 2))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2027, 12, 31), results[0].date)
        assertTrue(results[0].yearInferred)
    }

    @Test
    fun ambiguousDate() {
        val results = NoteDateExtractor.extract("05/06/2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 6, 5), results[0].date)
        assertTrue(results[0].ambiguous)
    }

    @Test
    fun notAmbiguousDate() {
        val results = NoteDateExtractor.extract("13/12/2026", LocalDate.of(2026, 1, 1))
        assertEquals(1, results.size)
        assertEquals(LocalDate.of(2026, 12, 13), results[0].date)
        assertTrue(!results[0].ambiguous)
    }

    @Test
    fun dropsInvalidDate() {
        val results = NoteDateExtractor.extract("31/02/2026", LocalDate.of(2026, 1, 1))
        assertTrue(results.isEmpty())
    }

    @Test
    fun ordersDueFirst() {
        val results = NoteDateExtractor.extract("Bill date 01-12-2026 Due date 31-12-2026", LocalDate.of(2026, 1, 1))
        assertEquals(2, results.size)
        assertEquals(LocalDate.of(2026, 12, 31), results[0].date)
        assertEquals(DateKind.Due, results[0].kind)
        assertEquals(LocalDate.of(2026, 12, 1), results[1].date)
        assertEquals(DateKind.Other, results[1].kind)
    }

    @Test
    fun ignoresAmountsTimesAndRefs() {
        val results = NoteDateExtractor.extract("Rs 1,850.00 at 10:30, ref 1234567890", LocalDate.of(2026, 1, 1))
        assertTrue(results.isEmpty())
    }

    @Test
    fun noDatesReturnsEmpty() {
        val results = NoteDateExtractor.extract("Hello world", LocalDate.of(2026, 1, 1))
        assertTrue(results.isEmpty())
    }
}
