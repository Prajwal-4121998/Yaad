package com.example.yaad.feature.talk.ui

import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction

sealed interface TalkPhase {
    data object Ready : TalkPhase
    data object ConsentNeeded : TalkPhase
    data object WaitingForSpeech : TalkPhase
    data object Thinking : TalkPhase
    data object NeedsApproval : TalkPhase
    data class Answered(val text: String?) : TalkPhase
    data class Stopped(val reason: StopReason?) : TalkPhase
    data class Problem(val problem: TalkProblem) : TalkPhase
}

enum class TalkProblem {
    NothingHeard,
    SpeechNotAvailable
}

data class PendingApproval(
    val action: ToolAction,
    val needsNotifications: Boolean
)

data class TalkState(
    val phase: TalkPhase = TalkPhase.Ready,
    val heard: String? = null,
    val rows: List<Step> = emptyList(),
    val pendingApproval: PendingApproval? = null,
    val answer: String? = null,
    val changes: List<ToolAction> = emptyList(),
    val speaking: Boolean = false,
    val stopReason: StopReason? = null,
    val problem: TalkProblem? = null,
    val speechUnavailable: Boolean = false,
    val steps: List<Step> = emptyList()
)

sealed interface TalkEvent {
    data object MicTapped : TalkEvent
    data object ConsentContinue : TalkEvent
    data object ConsentCancel : TalkEvent
    data class Heard(val text: String) : TalkEvent
    data object SpeechCancelled : TalkEvent
    data class SpeechFailed(val problem: TalkProblem) : TalkEvent
    data class Allow(val canNotify: Boolean) : TalkEvent
    data object Deny : TalkEvent
    data class NotificationResult(val granted: Boolean) : TalkEvent
    data object Stop : TalkEvent
    data object StopSpeaking : TalkEvent
    data object TryAgain : TalkEvent
    data object ScreenLeft : TalkEvent
}

sealed interface TalkEffect {
    data object LaunchSpeechInput : TalkEffect
    data object RequestNotificationPermission : TalkEffect
}
