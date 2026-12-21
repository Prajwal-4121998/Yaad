package com.example.yaad.feature.talk.ui

import app.cash.turbine.test
import com.example.yaad.feature.agent.domain.Agent
import com.example.yaad.feature.agent.domain.ApprovalAnswer
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolCall
import com.example.yaad.feature.agent.domain.ToolOutcome
import com.example.yaad.feature.agent.domain.ToolResult
import com.example.yaad.feature.agent.domain.ToolRunner
import com.example.yaad.feature.agent.domain.ToolSpec
import com.example.yaad.feature.agent.domain.Turn
import com.example.yaad.feature.talk.domain.SpeakResult
import com.example.yaad.feature.talk.domain.Speaker
import com.example.yaad.feature.talk.domain.VoiceConsent
import com.example.yaad.feature.talk.domain.SpokenReply
import com.example.yaad.feature.talk.domain.toSpeech
import com.example.yaad.feature.agent.ui.FakeAgentFactory
import com.example.yaad.feature.talk.domain.FakeSpokenLines
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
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

class FakeVoiceConsent(var consented: Boolean = false) : VoiceConsent {
    override suspend fun isGiven(): Boolean = consented
    override suspend fun give() { consented = true }
}

class FakeSpeaker : Speaker {
    var spokenText: String? = null
    var speakResult: SpeakResult = SpeakResult.Done
    var stopCalledCount = 0

    override suspend fun speak(text: String): SpeakResult {
        spokenText = text
        return speakResult
    }

    override fun stop() {
        stopCalledCount++
    }
}

class SuspendableSpeaker : Speaker {
    var spokenText: String? = null
    var stopCalledCount = 0
    val speakDeferred = CompletableDeferred<SpeakResult>()

    override suspend fun speak(text: String): SpeakResult {
        spokenText = text
        return speakDeferred.await()
    }

    override fun stop() {
        stopCalledCount++
        if (speakDeferred.isActive) {
            speakDeferred.complete(SpeakResult.Interrupted)
        }
    }
}

class FakeTalkAgentTool(
    override val spec: ToolSpec,
    private val actionHandler: () -> ToolAction = { ToolAction.Search("test") }
) : com.example.yaad.feature.agent.domain.AgentTool {
    override fun action(args: Map<String, kotlinx.serialization.json.JsonElement>): ToolAction = actionHandler()
    override suspend fun run(args: Map<String, kotlinx.serialization.json.JsonElement>): ToolResult {
        return ToolResult(buildJsonObject {})
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TalkViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val spokenLines = FakeSpokenLines()

    @Test
    fun a_noConsentMicTapGivesConsentNeeded() = runTest {
        val consent = FakeVoiceConsent(false)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(TalkPhase.Ready, awaitItem().phase)
            viewModel.onEvent(TalkEvent.MicTapped)
            val state = awaitItem()
            assertEquals(TalkPhase.ConsentNeeded, state.phase)
        }
    }

    @Test
    fun b_consentContinueGivesConsentAndEmitsLaunchSpeech() = runTest {
        val consent = FakeVoiceConsent(false)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.effects.test {
            viewModel.onEvent(TalkEvent.ConsentContinue)
            assertEquals(TalkEffect.LaunchSpeechInput, awaitItem())
            assertTrue(consent.consented)
            assertEquals(TalkPhase.WaitingForSpeech, viewModel.uiState.value.phase)
        }
    }

    @Test
    fun c_consentCancelGoesReady() = runTest {
        val consent = FakeVoiceConsent(false)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(TalkEvent.ConsentCancel)
        assertEquals(TalkPhase.Ready, viewModel.uiState.value.phase)
    }

    @Test
    fun d_consentedTapEmitsLaunchSpeechNoDialog() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.effects.test {
            viewModel.onEvent(TalkEvent.MicTapped)
            assertEquals(TalkEffect.LaunchSpeechInput, awaitItem())
            assertEquals(TalkPhase.WaitingForSpeech, viewModel.uiState.value.phase)
        }
    }

    @Test
    fun e_heardGoesThinkingThenAnsweredAndSpeaks() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("Found notes", emptyList(), 10) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Show bills"))

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.phase !is TalkPhase.Answered) {
                state = awaitItem()
            }
            assertEquals(TalkPhase.Answered("Found notes"), state.phase)
            assertEquals("Found notes I changed nothing.", speaker.spokenText)
        }
    }

    @Test
    fun f_blankHeardGivesNothingHeard() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("   "))

        assertEquals(TalkPhase.Problem(TalkProblem.NothingHeard), viewModel.uiState.value.phase)
    }

    @Test
    fun g_speechFailedAndCancelled() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("", emptyList(), 0) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(TalkEvent.SpeechFailed(TalkProblem.SpeechNotAvailable))
        assertEquals(TalkPhase.Problem(TalkProblem.SpeechNotAvailable), viewModel.uiState.value.phase)

        viewModel.onEvent(TalkEvent.SpeechCancelled)
        assertEquals(TalkPhase.Ready, viewModel.uiState.value.phase)
    }

    @Test
    fun h_denyMeansNothingChanged() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val tool = FakeTalkAgentTool(
            spec = ToolSpec("create_task", "Create Task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Task", null) }
        )
        val brain = com.example.yaad.feature.agent.domain.Brain { msg ->
            when (msg) {
                is com.example.yaad.feature.agent.domain.AgentMessage.Goal -> Turn(null, listOf(ToolCall("create_task", emptyMap())), 10)
                is com.example.yaad.feature.agent.domain.AgentMessage.ToolResults -> Turn("Done", emptyList(), 10)
            }
        }
        val factory = FakeAgentFactory { gate ->
            val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
            Agent(brain, runner)
        }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Add task"))

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.pendingApproval == null && state.phase !is TalkPhase.Answered && state.phase !is TalkPhase.Stopped) {
                state = awaitItem()
            }
            if (state.pendingApproval != null) {
                viewModel.onEvent(TalkEvent.Deny)
            }
            while (state.phase !is TalkPhase.Answered) {
                state = awaitItem()
            }
            assertTrue(state.changes.isEmpty())
            assertEquals("Done I changed nothing.", speaker.spokenText)
        }
    }

    @Test
    fun i_allowListsChange() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val action = ToolAction.AddTask("Task 1", null)
        val tool = FakeTalkAgentTool(
            spec = ToolSpec("create_task", "Create Task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { action }
        )
        val brain = com.example.yaad.feature.agent.domain.Brain { msg ->
            when (msg) {
                is com.example.yaad.feature.agent.domain.AgentMessage.Goal -> Turn(null, listOf(ToolCall("create_task", emptyMap())), 10)
                is com.example.yaad.feature.agent.domain.AgentMessage.ToolResults -> Turn("Done", emptyList(), 10)
            }
        }
        val factory = FakeAgentFactory { gate ->
            val runner = ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) }
            Agent(brain, runner)
        }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Add task"))

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.pendingApproval == null && state.phase !is TalkPhase.Answered) {
                state = awaitItem()
            }
            if (state.pendingApproval != null) {
                viewModel.onEvent(TalkEvent.Allow(true))
            }
            while (state.phase !is TalkPhase.Answered) {
                state = awaitItem()
            }
            assertEquals(listOf(action), state.changes)
            assertEquals("Done I changed one thing.", speaker.spokenText)
        }
    }

    @Test
    fun j_stopWhileThinking() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val brain = com.example.yaad.feature.agent.domain.Brain {
            delay(500L)
            Turn("Done", emptyList(), 10)
        }
        val factory = FakeAgentFactory { Agent(brain, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Goal"))

        viewModel.onEvent(TalkEvent.Stop)

        assertEquals(TalkPhase.Stopped(null), viewModel.uiState.value.phase)
        assertNull(speaker.spokenText)
    }

    @Test
    fun k_stopWhileNeedsApprovalClearsPending() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val tool = FakeTalkAgentTool(
            spec = ToolSpec("create_task", "Create Task", emptyList(), changesThings = true, needsNotifications = false),
            actionHandler = { ToolAction.AddTask("Task", null) }
        )
        val brain = com.example.yaad.feature.agent.domain.Brain {
            Turn(null, listOf(ToolCall("create_task", emptyMap())), 10)
        }
        val factory = FakeAgentFactory { gate ->
            Agent(brain, ToolRunner(listOf(tool)) { t, a -> gate.ask(a, t.spec.needsNotifications) })
        }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(TalkPhase.Ready, awaitItem().phase)
            viewModel.onEvent(TalkEvent.MicTapped)
            var state = awaitItem()
            while (state.phase !is TalkPhase.WaitingForSpeech) {
                state = awaitItem()
            }
            viewModel.onEvent(TalkEvent.Heard("Goal"))

            while (state.pendingApproval == null) {
                state = awaitItem()
            }
            assertNotNull(state.pendingApproval)

            viewModel.onEvent(TalkEvent.Stop)

            while (state.phase !is TalkPhase.Stopped || state.pendingApproval != null) {
                state = awaitItem()
            }
            assertEquals(TalkPhase.Stopped(null), state.phase)
            assertNull(state.pendingApproval)
        }
    }

    @Test
    fun l_screenLeftWhileAnsweredKeepsAnswer() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("Answer text", emptyList(), 10) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Goal"))

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.phase !is TalkPhase.Answered) {
                state = awaitItem()
            }
            viewModel.onEvent(TalkEvent.ScreenLeft)
            assertEquals("Answer text", viewModel.uiState.value.answer)
        }
    }

    @Test
    fun m_screenLeftWhileThinkingCancels() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val brain = com.example.yaad.feature.agent.domain.Brain {
            delay(500L)
            Turn("Done", emptyList(), 10)
        }
        val factory = FakeAgentFactory { Agent(brain, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Goal"))

        viewModel.onEvent(TalkEvent.ScreenLeft)
        assertEquals(TalkPhase.Stopped(null), viewModel.uiState.value.phase)
    }

    @Test
    fun n_micTapWhileSpeakingCallsStopAndEmitsLaunchSpeech() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = SuspendableSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("Answer", emptyList(), 10) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)

        viewModel.effects.test {
            viewModel.onEvent(TalkEvent.MicTapped)
            assertEquals(TalkEffect.LaunchSpeechInput, awaitItem())

            viewModel.onEvent(TalkEvent.Heard("Goal"))

            while (speaker.spokenText == null) {
                delay(10L)
            }

            viewModel.onEvent(TalkEvent.MicTapped)
            assertEquals(TalkEffect.LaunchSpeechInput, awaitItem())
            assertEquals(1, speaker.stopCalledCount)
        }
    }

    @Test
    fun o_heardAfterScreenLeftIgnored() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker()
        val factory = FakeAgentFactory { Agent({ Turn("Answer", emptyList(), 10) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.ScreenLeft)

        viewModel.onEvent(TalkEvent.Heard("Ignored"))
        assertEquals(TalkPhase.Ready, viewModel.uiState.value.phase)
    }

    @Test
    fun p_agentStopsWithStopReasonSpoken() = runTest {
        val stoppedStep = Step.Stopped(StopReason.MaxSteps, emptyList(), 100)
        var state = TalkState(phase = TalkPhase.Thinking)
        state = reduce(state, stoppedStep)
        assertEquals(TalkPhase.Stopped(StopReason.MaxSteps), state.phase)
        assertEquals("Max steps reached.", SpokenReply.Stopped(state.stopReason!!).toSpeech(spokenLines))
    }

    @Test
    fun q_speakerReturnsUnavailableSetsSpeechUnavailable() = runTest {
        val consent = FakeVoiceConsent(true)
        val speaker = FakeSpeaker().apply { speakResult = SpeakResult.Unavailable }
        val factory = FakeAgentFactory { Agent({ Turn("Answer", emptyList(), 10) }, ToolRunner(emptyList()) { _, _ -> ApprovalAnswer.Allow }) }

        val viewModel = TalkViewModel(factory, speaker, consent, spokenLines, mainDispatcherRule.testDispatcher)
        viewModel.onEvent(TalkEvent.MicTapped)
        viewModel.onEvent(TalkEvent.Heard("Goal"))

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.speechUnavailable) {
                state = awaitItem()
            }
            assertTrue(state.speechUnavailable)
            assertEquals("Answer", state.answer)
        }
    }
}
