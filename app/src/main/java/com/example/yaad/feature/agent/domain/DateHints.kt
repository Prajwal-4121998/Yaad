package com.example.yaad.feature.agent.domain

import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateHints {
    fun build(clock: Clock): String {
        val now = ZonedDateTime.now(clock)
        val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        val weekdayFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.US)

        val todayDate = now.format(dateFormatter)
        val todayWeekday = now.format(weekdayFormatter)
        val zone = now.zone.id

        val lines = mutableListOf<String>()
        lines.add("Today: $todayDate ($todayWeekday), Zone: $zone")
        for (i in 1..7) {
            val future = now.plusDays(i.toLong())
            val dateStr = future.format(dateFormatter)
            val weekdayStr = future.format(weekdayFormatter)
            lines.add("$weekdayStr $dateStr")
        }
        return lines.joinToString("\n")
    }
}
