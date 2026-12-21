package com.example.yaad.feature.talk.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.realChanges

fun reduce(state: TalkState, step: Step): TalkState {
    val newSteps = state.steps + step
    val newRows = if (step is Step.Calling || step is Step.Result) {
        state.rows + step
    } else {
        state.rows
    }

    val newChanges = realChanges(newSteps)

    var newPhase = state.phase
    var newAnswer = state.answer
    var newStopReason = state.stopReason

    when (step) {
        is Step.Answer -> {
            newPhase = TalkPhase.Answered(step.text)
            newAnswer = step.text
        }
        is Step.Stopped -> {
            newPhase = TalkPhase.Stopped(step.reason)
            newStopReason = step.reason
        }
        else -> {}
    }

    return state.copy(
        steps = newSteps,
        rows = newRows,
        changes = newChanges,
        phase = newPhase,
        answer = newAnswer,
        stopReason = newStopReason
    )
}
