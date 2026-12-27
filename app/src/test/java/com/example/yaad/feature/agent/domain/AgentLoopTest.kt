package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentLoopTest {

    private class FakeBrain(
        private val turns: List<Turn>
    ) : Brain {
        private var index = 0
        override suspend fun send(message: AgentMessage): Turn {
            if (index >= turns.size) {
                return Turn("Done", emptyList(), 100)
            }
            return turns[index++]
        }
    }

    private class FakeTool(
        override val spec: ToolSpec,
        private val actionToReturn: ToolAction,
        private val resultToReturn: ToolResult
    ) : AgentTool {
        override fun action(args: Map<String, JsonElement>): ToolAction = actionToReturn
        override suspend fun run(args: Map<String, JsonElement>): ToolResult = resultToReturn
    }

    @Test
    fun finishesAndReportsRealChanges() = runTest {
        val tool = FakeTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("Task", null),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(ToolCall("task", emptyMap())), 100),
                Turn("All done", emptyList(), 100)
            )
        )
        val agent = Agent(brain, runner)
        val steps = agent.run("Do task").toList()

        val changes = realChanges(steps)
        assertEquals(1, changes.size)
        assertTrue(steps.last() is Step.Answer)
    }

    @Test
    fun refusedChangeIsNotReported() = runTest {
        val tool = FakeTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("Task", null),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Denied, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Deny }
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(ToolCall("task", emptyMap())), 100),
                Turn("Refused", emptyList(), 100)
            )
        )
        val agent = Agent(brain, runner)
        val steps = agent.run("Do task").toList()

        val changes = realChanges(steps)
        assertTrue(changes.isEmpty())
    }

    @Test
    fun alreadyDoneIsNotAChange() = runTest {
        val tool = FakeTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("Task", null),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.AlreadyDone, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(ToolCall("task", emptyMap())), 100),
                Turn("Already done", emptyList(), 100)
            )
        )
        val agent = Agent(brain, runner)
        val steps = agent.run("Do task").toList()

        val changes = realChanges(steps)
        assertTrue(changes.isEmpty())
    }

    @Test
    fun stopsWhenStuck() = runTest {
        val tool = FakeTool(
            ToolSpec("search", "desc", emptyList(), changesThings = false, needsNotifications = false),
            ToolAction.Search("query"),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call = ToolCall("search", mapOf("q" to JsonPrimitive("1")))
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(call, call, call), 100)
            )
        )
        val agent = Agent(brain, runner)
        val steps = agent.run("Search").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.Stuck, stopped.reason)
    }

    @Test
    fun stopsAtMaxSteps() = runTest {
        val tool = FakeTool(
            ToolSpec("search", "desc", emptyList(), changesThings = false, needsNotifications = false),
            ToolAction.Search("query"),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call = ToolCall("search", emptyMap())
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(call), 100),
                Turn(null, listOf(call), 100),
                Turn(null, listOf(call), 100)
            )
        )
        val agent = Agent(brain, runner, maxSteps = 2)
        val steps = agent.run("Search").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.MaxSteps, stopped.reason)
    }

    @Test
    fun stopsAtTokenLimit() = runTest {
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(ToolCall("search", emptyMap())), 50_000)
            )
        )
        val runner = ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }
        val agent = Agent(brain, runner, maxTokens = 40_000)
        val steps = agent.run("Goal").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.TokenLimit, stopped.reason)
    }

    @Test
    fun stopsAtMaxChanges() = runTest {
        val tool = FakeTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("Task", null),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call = ToolCall("task", emptyMap())
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(call, call), 100)
            )
        )
        val agent = Agent(brain, runner, maxChanges = 1)
        val steps = agent.run("Goal").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.TooManyChanges, stopped.reason)
    }

    @Test
    fun brainErrorGivesModelUnavailable() = runTest {
        val brain = object : Brain {
            override suspend fun send(message: AgentMessage): Turn {
                throw RuntimeException("Network error")
            }
        }
        val runner = ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }
        val agent = Agent(brain, runner)
        val steps = agent.run("Goal").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.ModelUnavailable, stopped.reason)
    }

    @Test
    fun cancelWhilePendingApproval() = runTest {
        val tool = FakeTool(
            ToolSpec("task", "desc", emptyList(), changesThings = true, needsNotifications = false),
            ToolAction.AddTask("Task", null),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val gate = ApprovalGate()
        val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(ToolCall("task", emptyMap())), 100)
            )
        )
        val agent = Agent(brain, runner)

        val job = backgroundScope.launch {
            agent.run("Goal").toList()
        }

        while (gate.pending.value == null) {
            kotlinx.coroutines.yield()
        }

        job.cancel()
        job.join()

        assertNull(gate.pending.value)
    }

    @Test
    fun reachesMaxStepsThenReturnsFinalNoToolsText() = runTest {
        val tool = FakeTool(
            ToolSpec("search", "desc", emptyList(), changesThings = false, needsNotifications = false),
            ToolAction.Search("query"),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call1 = ToolCall("search", mapOf("q" to JsonPrimitive("1")))
        val call2 = ToolCall("search", mapOf("q" to JsonPrimitive("2")))
        val brain = FakeBrain(
            listOf(
                Turn(null, listOf(call1), 100),
                Turn(null, listOf(call2), 100),
                Turn("Here is the final text answer", emptyList(), 100)
            )
        )
        val agent = Agent(brain, runner, maxSteps = 2)
        val steps = agent.run("Search").toList()

        val lastStep = steps.last()
        assertTrue(lastStep is Step.Answer)
        assertEquals("Here is the final text answer", (lastStep as Step.Answer).text)
    }

    @Test
    fun repeatGuardStopsTheSameCall() = runTest {
        var runCount = 0
        val tool = object : AgentTool {
            override val spec = ToolSpec("search", "desc", emptyList(), changesThings = false, needsNotifications = false)
            override fun action(args: Map<String, JsonElement>) = ToolAction.Search("query")
            override suspend fun run(args: Map<String, JsonElement>): ToolResult {
                runCount++
                return ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
            }
        }
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call = ToolCall("search", mapOf("q" to JsonPrimitive("1")))

        var capturedMessage: AgentMessage? = null
        val brain = object : Brain {
            private var step = 0
            override suspend fun send(message: AgentMessage): Turn {
                step++
                return if (step == 1) {
                    Turn(null, listOf(call), 100)
                } else if (step == 2) {
                    capturedMessage = message
                    Turn(null, listOf(call), 100)
                } else {
                    capturedMessage = message
                    Turn("Done answering", emptyList(), 100)
                }
            }
        }

        val agent = Agent(brain, runner)
        val steps = agent.run("Search").toList()

        assertEquals(1, runCount)
        assertTrue(steps.isNotEmpty())
        val toolResultsMsg = capturedMessage as AgentMessage.ToolResults
        val resultJson = toolResultsMsg.results.first().json
        assertEquals("You already did this. Answer the user.", (resultJson["error"] as JsonPrimitive).content)
    }

    @Test
    fun finalCallFailsThenNeedsMoreStepsStays() = runTest {
        val tool = FakeTool(
            ToolSpec("search", "desc", emptyList(), changesThings = false, needsNotifications = false),
            ToolAction.Search("query"),
            ToolResult(JsonObject(emptyMap()), ToolOutcome.Done, 0)
        )
        val runner = ToolRunner(listOf(tool)) { _, _ -> ApprovalAnswer.Allow }
        val call1 = ToolCall("search", mapOf("q" to JsonPrimitive("1")))
        val call2 = ToolCall("search", mapOf("q" to JsonPrimitive("2")))

        val brain = object : Brain {
            private var count = 0
            override suspend fun send(message: AgentMessage): Turn {
                count++
                if (count == 1) return Turn(null, listOf(call1), 100)
                if (count == 2) return Turn(null, listOf(call2), 100)
                throw RuntimeException("Final call failed")
            }
        }

        val agent = Agent(brain, runner, maxSteps = 2)
        val steps = agent.run("Search").toList()

        val stopped = steps.last() as Step.Stopped
        assertEquals(StopReason.MaxSteps, stopped.reason)
    }
}
