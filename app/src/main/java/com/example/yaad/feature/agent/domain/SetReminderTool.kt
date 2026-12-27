package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

class SetReminderTool(
    private val reminderScheduler: ReminderScheduler,
    private val clock: Clock
) : AgentTool {
    override val spec = ToolSpec(
        name = "set_reminder",
        description = "Set a reminder",
        params = listOf(
            ToolParam("message", "Reminder message", required = true),
            ToolParam("whenText", "Reminder time", required = true)
        ),
        changesThings = true,
        needsNotifications = true
    )

    override fun action(args: Map<String, JsonElement>): ToolAction {
        val message = args.text("message")
        val whenText = args.text("whenText")
        return ToolAction.SetReminder(message, whenText)
    }

    override suspend fun run(args: Map<String, JsonElement>): ToolResult {
        val act = action(args) as ToolAction.SetReminder
        val targetTime = parseReminderTime(act.whenText, clock)

        val now = ZonedDateTime.now(clock)
        if (targetTime.isBefore(now)) {
            throw ToolError("Reminder time is in the past.")
        }
        if (targetTime.isAfter(now.plusDays(366))) {
            throw ToolError("Reminder cannot be set more than 366 days in the future.")
        }

        val result = reminderScheduler.schedule(targetTime, act.message)
        val outcome = when (result) {
            ScheduleResult.Set -> ToolOutcome.Done
            ScheduleResult.AlreadySet -> ToolOutcome.AlreadyDone
        }

        val json = buildJsonObject {
            put("success", JsonPrimitive(true))
            put("outcome", JsonPrimitive(outcome.name))
        }

        return ToolResult(
            json = json,
            outcome = outcome,
            sentCount = 0
        )
    }
}

private fun String.toDigitShape(): String {
    val masked = this.map { if (it.isDigit()) '9' else it }.joinToString("")
    return "$masked(len=${this.length})"
}

internal fun parseReminderTime(whenText: String, clock: Clock): ZonedDateTime {
    val raw = whenText.trim()
    val normalized = if (raw.length > 10 && raw[10] == ' ') {
        raw.substring(0, 10) + 'T' + raw.substring(11)
    } else {
        raw
    }

    try {
        return ZonedDateTime.parse(normalized).withZoneSameInstant(clock.zone)
    } catch (_: DateTimeParseException) {}

    try {
        return OffsetDateTime.parse(normalized).atZoneSameInstant(clock.zone)
    } catch (_: DateTimeParseException) {}

    try {
        return Instant.parse(normalized).atZone(clock.zone)
    } catch (_: DateTimeParseException) {}

    try {
        return LocalDateTime.parse(normalized).atZone(clock.zone)
    } catch (_: DateTimeParseException) {}

    throw ToolError(
        message = "Invalid reminder time: $whenText",
        badTimeShape = whenText.toDigitShape()
    )
}
