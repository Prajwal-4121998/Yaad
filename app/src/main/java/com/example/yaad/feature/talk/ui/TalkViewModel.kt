package com.example.yaad.feature.talk.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.AgentFactory
import com.example.yaad.feature.agent.domain.AgentStyle
import com.example.yaad.feature.agent.domain.ApprovalAnswer
import com.example.yaad.feature.agent.domain.ApprovalGate
import com.example.yaad.feature.agent.domain.ApprovalRequest
import com.example.yaad.feature.agent.domain.realChanges
import com.example.yaad.feature.talk.domain.SpeakResult
import com.example.yaad.feature.talk.domain.Speaker
import com.example.yaad.feature.talk.domain.SpokenLines
import com.example.yaad.feature.talk.domain.VoiceConsent
import com.example.yaad.feature.talk.domain.spokenReply
import com.example.yaad.feature.talk.domain.toSpeech
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TalkViewModel @Inject constructor(
    private val agentFactory: AgentFactory,
    private val speaker: Speaker,
    private val voiceConsent: VoiceConsent,
    private val spokenLines: SpokenLines,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val approvalGate = ApprovalGate()

    private val _uiState = MutableStateFlow(TalkState())
    val uiState: StateFlow<TalkState> = _uiState.asStateFlow()

    private val _effects = Channel<TalkEffect>(Channel.BUFFERED)
    val effects: Flow<TalkEffect> = _effects.receiveAsFlow()

    private var agentJob: Job? = null
    private var pendingNotificationReq: ApprovalRequest? = null

    init {
        viewModelScope.launch {
            approvalGate.pending.collect { request ->
                _uiState.update { state ->
                    state.copy(
                        pendingApproval = request?.let { PendingApproval(it.action, it.needsNotifications) },
                        phase = if (request != null) {
                            TalkPhase.NeedsApproval
                        } else if (state.phase is TalkPhase.NeedsApproval) {
                            TalkPhase.Thinking
                        } else {
                            state.phase
                        }
                    )
                }
            }
        }
    }

    fun onEvent(event: TalkEvent) {
        when (event) {
            is TalkEvent.MicTapped -> {
                handleMicTapped()
            }
            is TalkEvent.ConsentContinue -> {
                handleConsentContinue()
            }
            is TalkEvent.ConsentCancel -> {
                _uiState.update { it.copy(phase = TalkPhase.Ready) }
            }
            is TalkEvent.Heard -> {
                handleHeard(event.text)
            }
            is TalkEvent.SpeechCancelled -> {
                _uiState.update { it.copy(phase = TalkPhase.Ready) }
            }
            is TalkEvent.SpeechFailed -> {
                _uiState.update { it.copy(phase = TalkPhase.Problem(event.problem), problem = event.problem) }
            }
            is TalkEvent.Allow -> {
                handleAllow(event.canNotify)
            }
            is TalkEvent.Deny -> {
                approvalGate.pending.value?.answer?.complete(ApprovalAnswer.Deny)
            }
            is TalkEvent.NotificationResult -> {
                handleNotificationResult(event.granted)
            }
            is TalkEvent.Stop -> {
                handleStop()
            }
            is TalkEvent.StopSpeaking -> {
                speaker.stop()
                _uiState.update { it.copy(speaking = false) }
            }
            is TalkEvent.TryAgain -> {
                handleMicTapped()
            }
            is TalkEvent.ScreenLeft -> {
                handleScreenLeft()
            }
        }
    }

    private fun handleMicTapped() {
        val state = _uiState.value
        if (state.speaking) {
            speaker.stop()
            _uiState.update { it.copy(speaking = false) }
        }
        if (state.phase is TalkPhase.Thinking || state.phase is TalkPhase.NeedsApproval) {
            return
        }

        viewModelScope.launch {
            val consented = voiceConsent.isGiven()
            if (!consented) {
                _uiState.update { it.copy(phase = TalkPhase.ConsentNeeded) }
            } else {
                _uiState.update { it.copy(phase = TalkPhase.WaitingForSpeech) }
                _effects.trySend(TalkEffect.LaunchSpeechInput)
            }
        }
    }

    private fun handleConsentContinue() {
        viewModelScope.launch {
            voiceConsent.give()
            _uiState.update { it.copy(phase = TalkPhase.WaitingForSpeech) }
            _effects.trySend(TalkEffect.LaunchSpeechInput)
        }
    }

    private fun handleHeard(text: String) {
        val state = _uiState.value
        if (state.phase !is TalkPhase.WaitingForSpeech) return

        if (text.isBlank()) {
            _uiState.update {
                it.copy(
                    phase = TalkPhase.Problem(TalkProblem.NothingHeard),
                    problem = TalkProblem.NothingHeard,
                    heard = text
                )
            }
            return
        }

        agentJob?.cancel()
        _uiState.update {
            it.copy(
                phase = TalkPhase.Thinking,
                heard = text,
                answer = null,
                changes = emptyList(),
                rows = emptyList(),
                stopReason = null,
                speechUnavailable = false,
                steps = emptyList()
            )
        }

        agentJob = viewModelScope.launch(ioDispatcher) {
            val agent = agentFactory.create(approvalGate, AgentStyle.Voice)
            try {
                agent.run(text).collect { step ->
                    _uiState.update { currentState ->
                        reduce(currentState, step)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Handled in agent/reducer
            }

            val finalState = _uiState.value
            val reply = spokenReply(finalState.steps)
            if (reply != null) {
                val speechText = reply.toSpeech(spokenLines)
                _uiState.update { it.copy(speaking = true) }
                val result = speaker.speak(speechText)
                _uiState.update {
                    it.copy(
                        speaking = false,
                        speechUnavailable = (result == SpeakResult.Unavailable)
                    )
                }
            }
        }
    }

    private fun handleAllow(canNotify: Boolean) {
        val req = approvalGate.pending.value ?: return
        if (req.needsNotifications && !canNotify) {
            pendingNotificationReq = req
            _effects.trySend(TalkEffect.RequestNotificationPermission)
        } else {
            req.answer.complete(ApprovalAnswer.Allow)
        }
    }

    private fun handleNotificationResult(granted: Boolean) {
        val req = pendingNotificationReq
        pendingNotificationReq = null
        if (req != null) {
            val answer = if (granted) ApprovalAnswer.Allow else ApprovalAnswer.NoNotifications
            req.answer.complete(answer)
        }
    }

    private fun handleStop() {
        agentJob?.cancel()
        agentJob = null
        speaker.stop()
        approvalGate.pending.value?.answer?.complete(ApprovalAnswer.Deny)
        _uiState.update {
            it.copy(
                phase = TalkPhase.Stopped(null),
                pendingApproval = null,
                speaking = false,
                changes = realChanges(it.steps)
            )
        }
    }

    private fun handleScreenLeft() {
        agentJob?.cancel()
        agentJob = null
        speaker.stop()
        approvalGate.pending.value?.answer?.complete(ApprovalAnswer.Deny)
        _uiState.update { state ->
            when (state.phase) {
                is TalkPhase.Thinking, is TalkPhase.NeedsApproval -> {
                    state.copy(
                        phase = TalkPhase.Stopped(null),
                        pendingApproval = null,
                        speaking = false,
                        changes = realChanges(state.steps)
                    )
                }
                is TalkPhase.WaitingForSpeech -> {
                    state.copy(
                        phase = TalkPhase.Ready,
                        pendingApproval = null,
                        speaking = false
                    )
                }
                is TalkPhase.Answered -> {
                    state.copy(
                        speaking = false,
                        pendingApproval = null
                    )
                }
                else -> {
                    state.copy(
                        pendingApproval = null,
                        speaking = false
                    )
                }
            }
        }
    }
}
