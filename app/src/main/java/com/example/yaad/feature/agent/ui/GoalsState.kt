package com.example.yaad.feature.agent.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction

sealed interface GoalsPhase {
    data object Idle : GoalsPhase
    data object Running : GoalsPhase
    data object Finished : GoalsPhase
}

sealed interface GoalFinal {
    data object None : GoalFinal
    data class Answer(val text: String?) : GoalFinal
    data class Stopped(val reason: StopReason) : GoalFinal
    data object Cancelled : GoalFinal
}

data class GoalsState(
    val draft: String = "",
    val phase: GoalsPhase = GoalsPhase.Idle,
    val rows: List<Step> = emptyList(),
    val plan: List<String> = emptyList(),
    val pendingApproval: PendingApproval? = null,
    val final: GoalFinal = GoalFinal.None,
    val stepsCount: Int = 0,
    val tokens: Int = 0,
    val changes: List<ToolAction> = emptyList(),
    val steps: List<Step> = emptyList(),
    val notificationsBlocked: Boolean = false
)

sealed interface GoalsEvent {
    data class DraftChanged(val draft: String) : GoalsEvent
    data class ChipTapped(val goalText: String) : GoalsEvent
    data object Start : GoalsEvent
    data object Stop : GoalsEvent
    data class Allow(val canNotify: Boolean) : GoalsEvent
    data object Deny : GoalsEvent
    data class NotificationResult(val granted: Boolean) : GoalsEvent
}

sealed interface GoalsEffect {
    data object RequestNotificationPermission : GoalsEffect
}
