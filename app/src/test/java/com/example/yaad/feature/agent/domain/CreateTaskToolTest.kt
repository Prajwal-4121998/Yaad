package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate

class CreateTaskToolTest {

    private class FakeTaskStore(
        private val addResult: Boolean
    ) : TaskStore {
        override suspend fun addIfNew(title: String, due: LocalDate?): Boolean = addResult
        override fun all(): Flow<List<TaskItem>> = flowOf(emptyList())
        override suspend fun openTasks(): List<TaskItem> = emptyList()
        override suspend fun setDone(id: Long, done: Boolean) {}
    }

    @Test
    fun badDueThrowsToolError() = runTest {
        val store = FakeTaskStore(true)
        val tool = CreateTaskTool(store)
        try {
            tool.action(mapOf("title" to JsonPrimitive("Buy milk"), "due" to JsonPrimitive("invalid-date")))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            // expected
        }
    }

    @Test
    fun blankTitleThrowsToolError() = runTest {
        val store = FakeTaskStore(true)
        val tool = CreateTaskTool(store)
        try {
            tool.run(mapOf("title" to JsonPrimitive("   ")))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            // expected
        }
    }

    @Test
    fun newTaskReturnsDone() = runTest {
        val store = FakeTaskStore(true)
        val tool = CreateTaskTool(store)
        val result = tool.run(mapOf("title" to JsonPrimitive("Buy milk"), "due" to JsonPrimitive("2026-05-01")))
        assertEquals(ToolOutcome.Done, result.outcome)
    }

    @Test
    fun duplicateTaskReturnsAlreadyDone() = runTest {
        val store = FakeTaskStore(false)
        val tool = CreateTaskTool(store)
        val result = tool.run(mapOf("title" to JsonPrimitive("Buy milk")))
        assertEquals(ToolOutcome.AlreadyDone, result.outcome)
    }
}
