package com.example.yaad.feature.agent.ui

import app.cash.turbine.test
import com.example.yaad.feature.agent.domain.Agent
import com.example.yaad.feature.agent.domain.AgentFactory
import com.example.yaad.feature.agent.domain.AgentMessage
import com.example.yaad.feature.agent.domain.AgentStyle
import com.example.yaad.feature.agent.domain.ApprovalGate
import com.example.yaad.feature.agent.domain.Brain
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolCall
import com.example.yaad.feature.agent.domain.ToolOutcome
import com.example.yaad.feature.agent.domain.ToolRunner
import com.example.yaad.feature.agent.domain.ToolSpec
import com.example.yaad.feature.agent.domain.Turn
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeAgentFactory(
    private val agentFactory: (ApprovalGate) -> Agent
) : AgentFactory {
    var createCount = 0
    override fun create(gate: ApprovalGate, style: AgentStyle): Agent {
        createCount++
        return agentFactory(gate)
    }
}

class FakeGoalsAgentTool(
    override val spec: ToolSpec,
    private val actionHandler: () -> ToolAction = { ToolAction.Search("test") }
) : com.example.yaad.feature.agent.domain.AgentTool {
    override fun action(args: Map<String, kotlinx.serialization.json.JsonElement>): ToolAction = actionHandler()
    override suspend fun run(args: Map<String, kotlinx.serialization.json.JsonElement>) =
        com.example.yaad.feature.agent.domain.ToolResult(buildJsonObject { })
}

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun startShowsRowsInOrder() = runTest {
        val tool = FakeGoalsAgentTool(
            spec = ToolSpec("search", "Search", emptyList(), changesThings = false, needsNotifications = false),
            actionHandler = { ToolAction.Search("query") }
        )
        val brain = Brain { msg ->
            delay(50L)
            when (msg) {
                is AgentMessage.Goal -> Turn(null, listOf(ToolCall("search", emptyMap())), 50)
                is AgentMessage.ToolResults -> Turn("All done", emptyList(), 100)
            }
        }

        val factory = FakeAgentFactory { gate ->
            val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
            Agent(brain, runner)
        }

        val viewModel = GoalsViewModel(factory, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            var state = awaitItem()
            viewModel.onEvent(GoalsEvent.DraftChanged("Find notes"))
            state = awaitItem()
            assertEquals("Find notes", state.draft)

            viewModel.onEvent(GoalsEvent.Start)

            while (state.phase !is GoalsPhase.Running && state.phase !is GoalsPhase.Finished) {
                state = awaitItem()
            }
            assertEquals(GoalsPhase.Running, state.phase)

            while (state.phase !is GoalsPhase.Finished) {
                state = awaitItem()
            }
            assertEquals(GoalsPhase.Finished, state.phase)
            assertEquals(GoalFinal.Answer("All done"), state.final)
            assertTrue(state.rows.isNotEmpty())
        }
    }

    @Test
    fun startIgnoredWhileRunning() = runTest {
        val brain = Brain {
            delay(200L)
            Turn("Done", emptyList(), 10)
        }
        val factory = FakeAgentFactory { _ ->
            Agent(brain, ToolRunner(emptyList()) { _, _ -> com.example.yaad.feature.agent.domain.ApprovalAnswer.Allow })
        }

        val viewModel = GoalsViewModel(factory, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(GoalsEvent.DraftChanged("Goal 1"))
        viewModel.onEvent(GoalsEvent.Start)

        viewModel.onEvent(GoalsEvent.DraftChanged("Goal 2"))
        viewModel.onEvent(GoalsEvent.Start)

        assertEquals(1, factory.createCount)
    }

    @Test
    fun blankDraftDoesNotStart() = runTest {
        val factory = FakeAgentFactory { _ ->
            Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> com.example.yaad.feature.agent.domain.ApprovalAnswer.Allow })
        }

        val viewModel = GoalsViewModel(factory, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(GoalsEvent.Start)

        assertEquals(0, factory.createCount)
        assertEquals(GoalsPhase.Idle, viewModel.uiState.value.phase)
    }

    @Test
    fun denyKeepsChangesEmpty() = runTest {
        val tool = FakeGoalsAgentTool(
            spec = ToolSpec("create_task", "Create Task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Task", null) }
        )
        val brain = Brain { msg ->
            when (msg) {
                is AgentMessage.Goal -> Turn(null, listOf(ToolCall("create_task", emptyMap())), 50)
                is AgentMessage.ToolResults -> Turn("Done", emptyList(), 100)
            }
        }

        val factory = FakeAgentFactory { gate ->
            val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
            Agent(brain, runner)
        }

        val viewModel = GoalsViewModel(factory, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(GoalsEvent.DraftChanged("Create task"))
        viewModel.onEvent(GoalsEvent.Start)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.pendingApproval == null && state.phase !is GoalsPhase.Finished) {
                state = awaitItem()
            }
            assertNotNull(state.pendingApproval)

            viewModel.onEvent(GoalsEvent.Deny)

            while (state.phase !is GoalsPhase.Finished) {
                state = awaitItem()
            }
            assertEquals(GoalsPhase.Finished, state.phase)
            assertTrue(state.changes.isEmpty())
        }
    }

    @Test
    fun stopWhilePendingClearsCardAndWritesNothing() = runTest {
        val tool = FakeGoalsAgentTool(
            spec = ToolSpec("create_task", "Create Task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Task", null) }
        )
        val brain = Brain { msg ->
            when (msg) {
                is AgentMessage.Goal -> Turn(null, listOf(ToolCall("create_task", emptyMap())), 50)
                is AgentMessage.ToolResults -> Turn("Done", emptyList(), 100)
            }
        }

        val factory = FakeAgentFactory { gate ->
            val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
            Agent(brain, runner)
        }

        val viewModel = GoalsViewModel(factory, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(GoalsEvent.DraftChanged("Create task"))
        viewModel.onEvent(GoalsEvent.Start)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.pendingApproval == null && state.phase !is GoalsPhase.Finished) {
                state = awaitItem()
            }
            assertNotNull(state.pendingApproval)

            viewModel.onEvent(GoalsEvent.Stop)

            var stoppedState = awaitItem()
            while (stoppedState.pendingApproval != null || stoppedState.phase !is GoalsPhase.Finished) {
                stoppedState = awaitItem()
            }
            assertNull(stoppedState.pendingApproval)
            assertEquals(GoalsPhase.Finished, stoppedState.phase)
            assertEquals(GoalFinal.Cancelled, stoppedState.final)
        }
    }

    @Test
    fun stoppedKeepsReasonAndChanges() = runTest {
        val action = ToolAction.AddTask("Task 1", null)
        val step1 = Step.Calling(action)
        val step2 = Step.Result(action, ToolOutcome.Done, true)
        val stoppedStep = Step.Stopped(StopReason.MaxSteps, listOf(step1, step2), 500)

        var state = GoalsState(phase = GoalsPhase.Running)
        state = reduce(state, step1)
        state = reduce(state, step2)
        state = reduce(state, stoppedStep)

        assertEquals(GoalsPhase.Finished, state.phase)
        assertEquals(GoalFinal.Stopped(StopReason.MaxSteps), state.final)
        assertEquals(listOf(action), state.changes)
    }
}
