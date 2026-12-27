package com.example.yaad.feature.agent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TaskMatcherTest {

    @Test
    fun testSameTasks() {
        val date = LocalDate.of(2026, 5, 1)
        val list = listOf(
            TaskItem(1, "Pay electricity bill", date),
            TaskItem(2, "Buy milk", null)
        )

        // SAME
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "pay ELECTRICITY bill", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "  Pay   electricity bill. ", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "Pay the electricity bill", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "Pay electricity bills", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "Electricity bill pay", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "Remind me to pay electricity bill", date))
        assertTrue(TaskMatcher.isSameTask("Pay electricity bill", date, "Electricity bill payment", date))
        assertTrue(TaskMatcher.isSameTask("Buy milk", null, "buy milk", null))

        // DIFFERENT
        assertFalse(TaskMatcher.isSameTask("Pay electricity bill", date, "Pay water bill", date))
        assertFalse(TaskMatcher.isSameTask("Pay rent 5000", date, "Pay rent 6000", date))
        assertFalse(TaskMatcher.isSameTask("Pay electricity bill", date, "Pay electricity bill", LocalDate.of(2026, 5, 2)))
        assertFalse(TaskMatcher.isSameTask("Pay electricity bill", null, "Pay electricity bill", date))

        // buy milk with buy milk and bread
        assertFalse(TaskMatcher.isSameTask("buy milk", null, "buy milk and bread", null))

        // Boundary test at 0.75
        assertTrue(TaskMatcher.isSameTask("pay electricity bill", null, "pay electricity bill online", null))
        assertFalse(TaskMatcher.isSameTask("call mom", null, "call mom tonight", null))

        // findDuplicate
        val found = TaskMatcher.findDuplicate(list, "pay ELECTRICITY bill", date)
        assertNotNull(found)
        assertEquals(1L, found?.id)

        val notFound = TaskMatcher.findDuplicate(list, "Pay water bill", date)
        assertNull(notFound)
    }
}
