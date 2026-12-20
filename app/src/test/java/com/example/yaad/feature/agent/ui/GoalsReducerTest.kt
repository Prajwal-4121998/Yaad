package com.example.yaad.feature.agent.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsReducerTest {

    @Test
    fun reducerRowsInOrder() {
        val action1 = ToolAction.Search("query")
        val action2 = ToolAction.AddTask("Task 1", null)
        val step1 = Step.Calling(action1)
        val step2 = Step.Result(action1, ToolOutcome.Done, false)
        val step3 = Step.Calling(action2)
        val step4 = Step.Result(action2, ToolOutcome.Done, true)

        var state = GoalsState()
        state = reduce(state, step1)
        state = reduce(state, step2)
        state = reduce(state, step3)
        state = reduce(state, step4)

        assertEquals(listOf(step1, step2, step3, step4), state.rows)
    }

    @Test
    fun planFromShowPlan() {
        val action = ToolAction.ShowPlan(listOf("Step 1", "Step 2"))
        val step = Step.Calling(action)

        var state = GoalsState()
        state = reduce(state, step)

        assertEquals(listOf("Step 1", "Step 2"), state.plan)
    }

    @Test
    fun changesOnlyFromChangedTrue() {
        val action1 = ToolAction.Search("query")
        val action2 = ToolAction.AddTask("Task 1", null)
        val step1 = Step.Result(action1, ToolOutcome.Done, changed = false)
        val step2 = Step.Result(action2, ToolOutcome.Done, changed = true)

        var state = GoalsState()
        state = reduce(state, step1)
        state = reduce(state, step2)

        assertEquals(listOf(action2), state.changes)
    }
}
