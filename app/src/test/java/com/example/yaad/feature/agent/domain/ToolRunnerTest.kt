package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ToolRunnerTest {

    class DummyTool(
        override val spec: ToolSpec,
        private val actionToReturn: ToolAction,
        private val resultToReturn: ToolResult
    ) : AgentTool {
        override fun action(args: Map<String, JsonElement>): ToolAction = actionToReturn
        override suspend fun run(args: Map<String, JsonElement>): ToolResult = resultToReturn
    }

    @Test
    fun unknownToolReturnsError() = runTest {
        val runner = ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }
        val result = runner.run(ToolCall("unknown", emptyMap()))
        assertEquals(ToolStepKind.Unknown, result.step.kind)
        assertEquals(ToolOutcome.Failed, result.step.outcome)
        assertEquals("Unknown tool: unknown", result.json["error"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun denyApprovalReturnsDenied() = runTest {
        val tool = DummyTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("test", null),
            ToolResult(JsonObject(emptyMap()))
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Deny }
        val result = runner.run(ToolCall("task", emptyMap()))
        assertEquals(ToolOutcome.Denied, result.step.outcome)
        assertEquals("The user said no. Don't try it again.", result.json["error"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun noNotificationsReturnsBlocked() = runTest {
        val tool = DummyTool(
            ToolSpec("reminder", "desc", emptyList(), changesThings = true, needsNotifications = true),
            ToolAction.SetReminder("msg", "2026-01-01T10:00:00Z"),
            ToolResult(JsonObject(emptyMap()))
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.NoNotifications }
        val result = runner.run(ToolCall("reminder", emptyMap()))
        assertEquals(ToolOutcome.Blocked, result.step.outcome)
        assertEquals("Notifications are turned off on this phone, so the reminder can't show. Tell the user to turn them on in settings.", result.json["error"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun toolErrorGoesToModelAsIs() = runTest {
        val errorTool = object : AgentTool {
            override val spec = ToolSpec("err", "desc", emptyList(), changesThings = false, needsNotifications = false)
            override fun action(args: Map<String, JsonElement>) = ToolAction.Search("query")
            override suspend fun run(args: Map<String, JsonElement>): ToolResult {
                throw ToolError("Specific tool error message")
            }
        }
        val runner = ToolRunner(listOf(errorTool)) { _, _ -> ApprovalAnswer.Allow }
        val result = runner.run(ToolCall("err", emptyMap()))
        assertEquals(ToolOutcome.Failed, result.step.outcome)
        assertEquals("Specific tool error message", result.json["error"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun otherExceptionReturnsGenericMessage() = runTest {
        val boomTool = object : AgentTool {
            override val spec = ToolSpec("boom", "desc", emptyList(), changesThings = false, needsNotifications = false)
            override fun action(args: Map<String, JsonElement>) = ToolAction.Search("query")
            override suspend fun run(args: Map<String, JsonElement>): ToolResult {
                throw RuntimeException("Database crash")
            }
        }
        val runner = ToolRunner(listOf(boomTool)) { _, _ -> ApprovalAnswer.Allow }
        val result = runner.run(ToolCall("boom", emptyMap()))
        assertEquals(ToolOutcome.Failed, result.step.outcome)
        assertEquals("The tool failed. Tell the user.", result.json["error"]?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun cancellationExceptionIsRethrown() = runTest {
        val cancelTool = object : AgentTool {
            override val spec = ToolSpec("cancel", "desc", emptyList(), changesThings = false, needsNotifications = false)
            override fun action(args: Map<String, JsonElement>) = ToolAction.Search("query")
            override suspend fun run(args: Map<String, JsonElement>): ToolResult {
                throw CancellationException("Cancelled")
            }
        }
        val runner = ToolRunner(listOf(cancelTool)) { _, _ -> ApprovalAnswer.Allow }
        try {
            runner.run(ToolCall("cancel", emptyMap()))
            fail("Expected CancellationException")
        } catch (e: CancellationException) {
            // expected
        }
    }
}
