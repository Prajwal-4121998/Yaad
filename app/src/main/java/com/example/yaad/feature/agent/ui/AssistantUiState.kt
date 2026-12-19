package com.example.yaad.feature.agent.ui

import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolStep

data class PendingApproval(
    val action: ToolAction,
    val needsNotifications: Boolean
)

sealed interface AssistantMessage {
    data class User(val text: String) : AssistantMessage
    data class Assistant(val text: String?, val sentCount: Int) : AssistantMessage
    data class Steps(val steps: List<ToolStep>) : AssistantMessage
    data object Failed : AssistantMessage
    data object NeedsMoreSteps : AssistantMessage
}

data class AssistantUiState(
    val messages: List<AssistantMessage> = emptyList(),
    val draft: String = "",
    val working: Boolean = false,
    val pending: PendingApproval? = null,
    val notificationsBlocked: Boolean = false
)

sealed interface AssistantEvent {
    data class DraftChanged(val draft: String) : AssistantEvent
    data object Send : AssistantEvent
    data class Allow(val canNotify: Boolean) : AssistantEvent
    data object Deny : AssistantEvent
    data class NotificationResult(val granted: Boolean) : AssistantEvent
}

sealed interface AssistantEffect {
    data object RequestNotificationPermission : AssistantEffect
}
