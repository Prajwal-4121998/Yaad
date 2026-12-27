package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class SetReminderToolTest {

    private val fixedInstant = Instant.parse("2026-04-01T12:00:00Z")
    private val clock = Clock.fixed(fixedInstant, ZoneId.of("UTC"))

    private class FakeReminderScheduler(
        private val scheduleResult: ScheduleResult
    ) : ReminderScheduler {
        var lastScheduledAt: ZonedDateTime? = null
        override suspend fun schedule(at: ZonedDateTime, message: String): ScheduleResult {
            lastScheduledAt = at
            return scheduleResult
        }
    }

    @Test
    fun pastTimeThrowsToolError() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        try {
            tool.run(mapOf(
                "message" to JsonPrimitive("Test"),
                "whenText" to JsonPrimitive("2026-04-01T11:00:00Z")
            ))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            assertEquals("Reminder time is in the past.", e.message)
        }
    }

    @Test
    fun farFutureThrowsToolError() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        try {
            tool.run(mapOf(
                "message" to JsonPrimitive("Test"),
                "whenText" to JsonPrimitive("2028-05-01T12:00:00Z")
            ))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            assertEquals("Reminder cannot be set more than 366 days in the future.", e.message)
        }
    }

    @Test
    fun plainTimeValid() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02T12:00")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun secondsValid() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02T12:00:00")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun spaceInsteadOfTValid() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02 12:00")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun offsetInSameZoneValid() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02T12:00:00Z")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun offsetInDifferentZoneConvertedCorrectly() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        // 2026-04-01T15:00:00+05:00 is 2026-04-01T10:00:00Z, which is in the past relative to fixed 12:00:00Z
        try {
            tool.run(mapOf(
                "message" to JsonPrimitive("Test"),
                "whenText" to JsonPrimitive("2026-04-01T15:00:00+05:00")
            ))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            assertEquals("Reminder time is in the past.", e.message)
        }

        // 2026-04-01T19:00:00+05:00 is 2026-04-01T14:00:00Z, which is in the future
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-01T19:00:00+05:00")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun garbageRejected() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        try {
            tool.run(mapOf(
                "message" to JsonPrimitive("Test"),
                "whenText" to JsonPrimitive("garbage-time")
            ))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            assertEquals("Invalid reminder time: garbage-time", e.message)
        }
    }

    @Test
    fun validReminderReturnsDone() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.Set)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02T12:00:00Z")
        ))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun alreadySetReturnsAlreadyDone() = runTest {
        val scheduler = FakeReminderScheduler(ScheduleResult.AlreadySet)
        val tool = SetReminderTool(scheduler, clock)
        val result = tool.run(mapOf(
            "message" to JsonPrimitive("Test"),
            "whenText" to JsonPrimitive("2026-04-02T12:00:00Z")
        ))
        assertEquals(ToolOutcome.AlreadyDone, result.outcome)
    }
}
