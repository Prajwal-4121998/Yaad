package com.example.yaad.feature.agent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class DateHintsTest {

    @Test
    fun testTodayAndWeekdayAreRight() {
        val instant = Instant.parse("2026-12-25T10:00:00Z")
        val clock = Clock.fixed(instant, ZoneId.of("UTC"))
        val result = DateHints.build(clock)
        assertTrue(result.contains("2026-12-25"))
        assertTrue(result.contains("Friday"))
        assertTrue(result.contains("UTC"))
    }

    @Test
    fun testNextSevenDaysInOrderStartFromTomorrow() {
        val instant = Instant.parse("2026-12-25T10:00:00Z")
        val clock = Clock.fixed(instant, ZoneId.of("UTC"))
        val result = DateHints.build(clock)
        val lines = result.lines()
        assertEquals("Saturday 2026-12-26", lines[1])
        assertEquals("Sunday 2026-12-27", lines[2])
        assertEquals("Monday 2026-12-28", lines[3])
        assertEquals("Tuesday 2026-12-29", lines[4])
        assertEquals("Wednesday 2026-12-30", lines[5])
        assertEquals("Thursday 2026-12-31", lines[6])
        assertEquals("Friday 2027-01-01", lines[7])
    }

    @Test
    fun testYearChangesAcrossNewYear() {
        val instant = Instant.parse("2026-12-31T10:00:00Z")
        val clock = Clock.fixed(instant, ZoneId.of("UTC"))
        val result = DateHints.build(clock)
        val lines = result.lines()
        assertTrue(lines[0].contains("2026-12-31"))
        assertEquals("Friday 2027-01-01", lines[1])
    }

    @Test
    fun testZoneIsAsiaKolkata() {
        val instant = Instant.parse("2026-12-25T10:00:00Z")
        val zone = ZoneId.of("Asia/Kolkata")
        val clock = Clock.fixed(instant, zone)
        val result = DateHints.build(clock)
        assertTrue(result.contains("Asia/Kolkata"))
    }

    @Test
    fun testAgentRulesGuards() {
        val rulesText = AgentRules.TEXT
        assertTrue(rulesText.contains("do NOT call setReminder"))
        assertTrue(rulesText.contains("yyyy-MM-dd"))
    }
}
