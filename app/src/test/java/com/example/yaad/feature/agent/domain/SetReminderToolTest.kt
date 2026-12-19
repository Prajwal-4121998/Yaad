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
        override suspend fun schedule(at: ZonedDateTime, message: String): ScheduleResult {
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
