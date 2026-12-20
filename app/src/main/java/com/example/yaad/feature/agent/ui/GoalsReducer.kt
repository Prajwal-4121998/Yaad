package com.example.yaad.feature.agent.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.realChanges

fun reduce(state: GoalsState, step: Step): GoalsState {
    val newSteps = state.steps + step
    val newRows = if (step is Step.Calling || step is Step.Result) {
        state.rows + step
    } else {
        state.rows
    }

    var newPlan = state.plan
    if (step is Step.Calling && step.action is ToolAction.ShowPlan) {
        newPlan = step.action.items
    } else if (step is Step.Result && step.action is ToolAction.ShowPlan) {
        newPlan = step.action.items
    }

    val newTokens = when (step) {
        is Step.Answer -> step.tokens
        is Step.Stopped -> step.tokens
        else -> state.tokens
    }

    val newFinal = when (step) {
        is Step.Answer -> GoalFinal.Answer(step.text)
        is Step.Stopped -> GoalFinal.Stopped(step.reason)
        else -> state.final
    }

    val newPhase = if (step is Step.Answer || step is Step.Stopped) {
        GoalsPhase.Finished
    } else {
        state.phase
    }

    val newChanges = realChanges(newSteps)

    return state.copy(
        steps = newSteps,
        rows = newRows,
        plan = newPlan,
        tokens = newTokens,
        final = newFinal,
        phase = newPhase,
        stepsCount = newSteps.size,
        changes = newChanges
    )
}
