package com.example.yaad.feature.agent.domain

sealed interface Step {
    data class Calling(val action: ToolAction) : Step
    data class Result(val action: ToolAction, val outcome: ToolOutcome, val changed: Boolean) : Step
    data class Answer(val text: String?, val steps: List<Step>, val tokens: Int) : Step
    data class Stopped(val reason: StopReason, val steps: List<Step>, val tokens: Int) : Step
}

enum class StopReason {
    MaxSteps,
    TokenLimit,
    Stuck,
    TooManyChanges,
    ModelUnavailable
}

fun realChanges(steps: List<Step>): List<ToolAction> {
    return steps.filterIsInstance<Step.Result>().filter { it.changed }.map { it.action }
}
