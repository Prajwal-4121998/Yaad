package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ListTasksToolTest {

    private class FakeTaskStore(
        private val tasksToReturn: List<TaskItem>
    ) : TaskStore {
        override suspend fun addIfNew(title: String, due: LocalDate?): Boolean = true
        override fun all(): Flow<List<TaskItem>> = flowOf(emptyList())
        override suspend fun openTasks(): List<TaskItem> = tasksToReturn
        override suspend fun setDone(id: Long, done: Boolean) {}
    }

    @Test
    fun listTasksReturnsOpenTasks() = runTest {
        val store = FakeTaskStore(listOf(TaskItem(1, "Task 1", LocalDate.parse("2026-06-01"))))
        val tool = ListTasksTool(store)
        val result = tool.run(emptyMap())
        assertEquals(ToolOutcome.Done, result.outcome)
    }
}
