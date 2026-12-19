package com.example.yaad.feature.agent.ui

import app.cash.turbine.test
import com.example.yaad.feature.agent.domain.AgentAssistant
import com.example.yaad.feature.agent.domain.AgentException
import com.example.yaad.feature.agent.domain.AgentReply
import com.example.yaad.feature.agent.domain.AgentTool
import com.example.yaad.feature.agent.domain.RunResult
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolCall
import com.example.yaad.feature.agent.domain.ToolOutcome
import com.example.yaad.feature.agent.domain.ToolResult
import com.example.yaad.feature.agent.domain.ToolRunner
import com.example.yaad.feature.agent.domain.ToolSpec
import com.example.yaad.feature.agent.domain.ToolStep
import com.example.yaad.feature.agent.domain.ToolStepKind
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeAgentAssistant : AgentAssistant {
    var askHandler: (suspend (String, ToolRunner) -> AgentReply)? = null

    override suspend fun ask(message: String, runner: ToolRunner): AgentReply {
        val handler = askHandler ?: throw IllegalStateException("askHandler not set")
        return handler(message, runner)
    }
}

class FakeAgentTool(
    override val spec: ToolSpec,
    private val actionHandler: (Map<String, JsonElement>) -> ToolAction = { ToolAction.Search("test") },
    private val runHandler: suspend (Map<String, JsonElement>) -> ToolResult = { ToolResult(buildJsonObject { }) }
) : AgentTool {
    override fun action(args: Map<String, JsonElement>): ToolAction = actionHandler(args)
    override suspend fun run(args: Map<String, JsonElement>): ToolResult = runHandler(args)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun sendWorkingReplyFlow() = runTest {
        val assistant = FakeAgentAssistant()
        assistant.askHandler = { _, _ ->
            AgentReply(text = "Hello back!", steps = emptyList(), sentCount = 0, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, emptyList(), mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(AssistantUiState(), awaitItem())

            viewModel.onEvent(AssistantEvent.DraftChanged("Hello"))
            assertEquals(AssistantUiState(draft = "Hello"), awaitItem())

            viewModel.onEvent(AssistantEvent.Send)

            val workingState = awaitItem()
            assertEquals("", workingState.draft)
            assertTrue(workingState.working)
            assertEquals(listOf(AssistantMessage.User("Hello")), workingState.messages)

            val replyState = awaitItem()
            assertFalse(replyState.working)
            assertEquals(
                listOf(
                    AssistantMessage.User("Hello"),
                    AssistantMessage.Assistant("Hello back!", 0)
                ),
                replyState.messages
            )
        }
    }

    @Test
    fun approvalCardAppearsAndClearsWithAllow() = runTest {
        val assistant = FakeAgentAssistant()
        val tool = FakeAgentTool(
            spec = ToolSpec("create_task", "Create task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Buy groceries", null) }
        )

        var runResult: RunResult? = null
        assistant.askHandler = { _, runner ->
            runResult = runner.run(ToolCall("create_task", emptyMap()))
            AgentReply(text = "Task created", steps = emptyList(), sentCount = 0, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, listOf(tool), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Create a task"))

        viewModel.uiState.test {
            assertEquals(AssistantUiState(draft = "Create a task"), awaitItem())

            viewModel.onEvent(AssistantEvent.Send)

            val workingState = awaitItem()
            assertTrue(workingState.working)
            assertNull(workingState.pending)

            val pendingState = awaitItem()
            assertTrue(pendingState.working)
            assertEquals(
                PendingApproval(ToolAction.AddTask("Buy groceries", null), needsNotifications = false),
                pendingState.pending
            )

            viewModel.onEvent(AssistantEvent.Allow(canNotify = true))

            val finalState = awaitItem()
            assertFalse(finalState.working)
            assertNull(finalState.pending)
            assertEquals(ToolOutcome.Done, runResult?.step?.outcome)
        }
    }

    @Test
    fun approvalCardAppearsAndClearsWithDeny() = runTest {
        val assistant = FakeAgentAssistant()
        val tool = FakeAgentTool(
            spec = ToolSpec("create_task", "Create task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Buy groceries", null) }
        )

        var runResult: RunResult? = null
        assistant.askHandler = { _, runner ->
            runResult = runner.run(ToolCall("create_task", emptyMap()))
            AgentReply(text = "Task denied", steps = emptyList(), sentCount = 0, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, listOf(tool), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Create a task"))

        viewModel.uiState.test {
            awaitItem() // initial with draft

            viewModel.onEvent(AssistantEvent.Send)

            val workingState = awaitItem()
            assertTrue(workingState.working)
            assertNull(workingState.pending)

            val pendingState = awaitItem()
            assertTrue(pendingState.working)
            assertEquals(
                PendingApproval(ToolAction.AddTask("Buy groceries", null), needsNotifications = false),
                pendingState.pending
            )

            viewModel.onEvent(AssistantEvent.Deny)

            val finalState = awaitItem()
            assertFalse(finalState.working)
            assertNull(finalState.pending)
            assertEquals(ToolOutcome.Denied, runResult?.step?.outcome)
        }
    }

    @Test
    fun permissionFlowGrantedAndDenied() = runTest {
        val assistant = FakeAgentAssistant()
        val tool = FakeAgentTool(
            spec = ToolSpec("set_reminder", "Set reminder", emptyList(), changesThings = true, needsNotifications = true),
            actionHandler = { ToolAction.SetReminder("Call dentist", "2026-04-01T10:00:00Z") }
        )

        var runResult: RunResult? = null
        assistant.askHandler = { _, runner ->
            runResult = runner.run(ToolCall("set_reminder", emptyMap()))
            AgentReply(text = "Reminder handled", steps = emptyList(), sentCount = 0, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, listOf(tool), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Remind me"))
        viewModel.onEvent(AssistantEvent.Send)

        viewModel.effects.test {
            viewModel.onEvent(AssistantEvent.Allow(canNotify = false))

            assertEquals(AssistantEffect.RequestNotificationPermission, awaitItem())

            viewModel.onEvent(AssistantEvent.NotificationResult(granted = true))
        }

        assertEquals(ToolOutcome.Done, runResult?.step?.outcome)
        assertFalse(viewModel.uiState.value.notificationsBlocked)
    }

    @Test
    fun permissionFlowDeniedSetsNotificationsBlocked() = runTest {
        val assistant = FakeAgentAssistant()
        val tool = FakeAgentTool(
            spec = ToolSpec("set_reminder", "Set reminder", emptyList(), changesThings = true, needsNotifications = true),
            actionHandler = { ToolAction.SetReminder("Call dentist", "2026-04-01T10:00:00Z") }
        )

        var runResult: RunResult? = null
        assistant.askHandler = { _, runner ->
            runResult = runner.run(ToolCall("set_reminder", emptyMap()))
            AgentReply(text = "Reminder blocked", steps = emptyList(), sentCount = 0, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, listOf(tool), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Remind me"))
        viewModel.onEvent(AssistantEvent.Send)

        viewModel.effects.test {
            viewModel.onEvent(AssistantEvent.Allow(canNotify = false))
            assertEquals(AssistantEffect.RequestNotificationPermission, awaitItem())

            viewModel.onEvent(AssistantEvent.NotificationResult(granted = false))
        }

        assertEquals(ToolOutcome.Blocked, runResult?.step?.outcome)
        assertTrue(viewModel.uiState.value.notificationsBlocked)
    }

    @Test
    fun failedExceptionBecomesFailedMessage() = runTest {
        val assistant = FakeAgentAssistant()
        assistant.askHandler = { _, _ ->
            throw AgentException(retryable = true)
        }

        val viewModel = AssistantViewModel(assistant, emptyList(), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Do something"))
        viewModel.onEvent(AssistantEvent.Send)

        val state = viewModel.uiState.value
        assertFalse(state.working)
        assertEquals(
            listOf(
                AssistantMessage.User("Do something"),
                AssistantMessage.Failed
            ),
            state.messages
        )
    }

    @Test
    fun sendIgnoredWhileWorking() = runTest {
        val assistant = FakeAgentAssistant()
        assistant.askHandler = { _, _ ->
            delay(100)
            AgentReply("Finished", emptyList(), 0, false)
        }

        val viewModel = AssistantViewModel(assistant, emptyList(), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("First message"))
        viewModel.onEvent(AssistantEvent.Send)

        viewModel.onEvent(AssistantEvent.DraftChanged("Second message"))
        viewModel.onEvent(AssistantEvent.Send)

        assertEquals("Second message", viewModel.uiState.value.draft)
    }

    @Test
    fun stepsAreShownWithRealOutcomes() = runTest {
        val assistant = FakeAgentAssistant()
        val steps = listOf(
            ToolStep(ToolStepKind.SearchNotes, ToolOutcome.Done),
            ToolStep(ToolStepKind.CreateTask, ToolOutcome.Done)
        )
        assistant.askHandler = { _, _ ->
            AgentReply(text = "Completed tasks", steps = steps, sentCount = 2, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, emptyList(), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Search and create"))
        viewModel.onEvent(AssistantEvent.Send)

        val state = viewModel.uiState.value
        assertEquals(
            listOf(
                AssistantMessage.User("Search and create"),
                AssistantMessage.Steps(steps),
                AssistantMessage.Assistant("Completed tasks", 2)
            ),
            state.messages
        )
    }

    @Test
    fun sentCountIsKept() = runTest {
        val assistant = FakeAgentAssistant()
        assistant.askHandler = { _, _ ->
            AgentReply(text = "Found 4 notes", steps = emptyList(), sentCount = 4, needsMoreSteps = false)
        }

        val viewModel = AssistantViewModel(assistant, emptyList(), mainDispatcherRule.testDispatcher)
        viewModel.onEvent(AssistantEvent.DraftChanged("Search notes"))
        viewModel.onEvent(AssistantEvent.Send)

        val state = viewModel.uiState.value
        val lastMessage = state.messages.last() as AssistantMessage.Assistant
        assertEquals(4, lastMessage.sentCount)
        assertEquals("Found 4 notes", lastMessage.text)
    }
}
