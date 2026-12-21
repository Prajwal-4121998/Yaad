package com.example.yaad.feature.talk.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TalkReducerTest {

    @Test
    fun callingAddsRow() {
        val action = ToolAction.Search("query")
        val step = Step.Calling(action)

        var state = TalkState()
        state = reduce(state, step)

        assertEquals(listOf(step), state.rows)
    }

    @Test
    fun resultUpdatesRow() {
        val action = ToolAction.Search("query")
        val step1 = Step.Calling(action)
        val step2 = Step.Result(action, ToolOutcome.Done, false)

        var state = TalkState()
        state = reduce(state, step1)
        state = reduce(state, step2)

        assertEquals(listOf(step1, step2), state.rows)
    }

    @Test
    fun refusedWriteNotInChanges() {
        val action = ToolAction.AddTask("Task", null)
        val step = Step.Result(action, ToolOutcome.Done, changed = false)

        var state = TalkState()
        state = reduce(state, step)

        assertTrue(state.changes.isEmpty())
    }

    @Test
    fun answerStateUpdated() {
        val step = Step.Answer("Done", emptyList(), 10)

        var state = TalkState()
        state = reduce(state, step)

        assertEquals(TalkPhase.Answered("Done"), state.phase)
        assertEquals("Done", state.answer)
    }

    @Test
    fun stoppedStateUpdated() {
        val step = Step.Stopped(StopReason.MaxSteps, emptyList(), 10)

        var state = TalkState()
        state = reduce(state, step)

        assertEquals(TalkPhase.Stopped(StopReason.MaxSteps), state.phase)
        assertEquals(StopReason.MaxSteps, state.stopReason)
    }

    @Test
    fun showPlanIgnored() {
        val action = ToolAction.ShowPlan(listOf("Plan 1"))
        val step = Step.Calling(action)

        var state = TalkState()
        state = reduce(state, step)

        assertTrue(state.changes.isEmpty())
    }
}
