package com.example.yaad.feature.agent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.AgentFactory
import com.example.yaad.feature.agent.domain.ApprovalAnswer
import com.example.yaad.feature.agent.domain.ApprovalGate
import com.example.yaad.feature.agent.domain.ApprovalRequest
import com.example.yaad.feature.agent.domain.realChanges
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
class GoalsViewModel @Inject constructor(
    private val agentFactory: AgentFactory,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val approvalGate = ApprovalGate()

    private val _uiState = MutableStateFlow(GoalsState())
    val uiState: StateFlow<GoalsState> = _uiState.asStateFlow()

    private val _effects = Channel<GoalsEffect>(Channel.BUFFERED)
    val effects: Flow<GoalsEffect> = _effects.receiveAsFlow()

    private var agentJob: Job? = null
    private var pendingNotificationReq: ApprovalRequest? = null

    init {
        viewModelScope.launch {
            approvalGate.pending.collect { request ->
                _uiState.update { state ->
                    state.copy(
                        pendingApproval = request?.let { PendingApproval(it.action, it.needsNotifications) }
                    )
                }
            }
        }
    }

    fun onEvent(event: GoalsEvent) {
        when (event) {
            is GoalsEvent.DraftChanged -> {
                _uiState.update { it.copy(draft = event.draft) }
            }
            is GoalsEvent.ChipTapped -> {
                _uiState.update { it.copy(draft = event.goalText) }
            }
            is GoalsEvent.Start -> {
                handleStart()
            }
            is GoalsEvent.Stop -> {
                handleStop()
            }
            is GoalsEvent.Allow -> {
                handleAllow(event.canNotify)
            }
            is GoalsEvent.Deny -> {
                handleDeny()
            }
            is GoalsEvent.NotificationResult -> {
                handleNotificationResult(event.granted)
            }
        }
    }

    private fun handleStart() {
        val state = _uiState.value
        if (state.phase is GoalsPhase.Running || state.draft.isBlank()) return

        val goal = state.draft
        agentJob?.cancel()
        agentJob = viewModelScope.launch(ioDispatcher) {
            _uiState.update {
                GoalsState(
                    draft = "",
                    phase = GoalsPhase.Running
                )
            }

            val agent = agentFactory.create(approvalGate)
            try {
                agent.run(goal).collect { step ->
                    _uiState.update { currentState ->
                        reduce(currentState, step)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Agent errors are handled as Step.Stopped by Agent class.
            }
        }
    }

    private fun handleStop() {
        agentJob?.cancel()
        agentJob = null
        _uiState.update { state ->
            state.copy(
                phase = GoalsPhase.Finished,
                pendingApproval = null,
                final = GoalFinal.Cancelled,
                changes = realChanges(state.steps)
            )
        }
    }

    private fun handleAllow(canNotify: Boolean) {
        val req = approvalGate.pending.value ?: return
        if (req.needsNotifications && !canNotify) {
            pendingNotificationReq = req
            _effects.trySend(GoalsEffect.RequestNotificationPermission)
        } else {
            req.answer.complete(ApprovalAnswer.Allow)
        }
    }

    private fun handleDeny() {
        val req = approvalGate.pending.value ?: return
        req.answer.complete(ApprovalAnswer.Deny)
    }

    private fun handleNotificationResult(granted: Boolean) {
        if (!granted) {
            _uiState.update { it.copy(notificationsBlocked = true) }
        }
        val req = pendingNotificationReq
        pendingNotificationReq = null
        if (req != null) {
            val answer = if (granted) ApprovalAnswer.Allow else ApprovalAnswer.NoNotifications
            req.answer.complete(answer)
        }
    }
}
