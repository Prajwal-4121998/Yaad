package com.example.yaad.feature.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

class ReminderFormatterTest {

    @Test
    fun testFormatReminderWhenText() {
        val whenText = "2027-01-02T09:00"
        val zone = ZoneId.of("UTC")
        val formatted = whenText.toFormattedReminderString(Locale.US, zone)
        assertEquals("Sat, 2 Jan 2027, 9:00 AM", formatted)
    }
}
