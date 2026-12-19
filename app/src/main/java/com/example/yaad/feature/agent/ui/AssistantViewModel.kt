package com.example.yaad.feature.agent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.AgentAssistant
import com.example.yaad.feature.agent.domain.AgentException
import com.example.yaad.feature.agent.domain.AgentTool
import com.example.yaad.feature.agent.domain.ApprovalAnswer
import com.example.yaad.feature.agent.domain.ApprovalGate
import com.example.yaad.feature.agent.domain.ApprovalRequest
import com.example.yaad.feature.agent.domain.ToolRunner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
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
class AssistantViewModel @Inject constructor(
    private val agentAssistant: AgentAssistant,
    tools: @JvmSuppressWildcards List<AgentTool>,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val approvalGate = ApprovalGate()
    private val runner = ToolRunner(tools) { tool, action ->
        approvalGate.ask(action, tool.spec.needsNotifications)
    }

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _effects = Channel<AssistantEffect>(Channel.BUFFERED)
    val effects: Flow<AssistantEffect> = _effects.receiveAsFlow()

    private var pendingNotificationReq: ApprovalRequest? = null

    init {
        viewModelScope.launch {
            approvalGate.pending.collect { request ->
                _uiState.update { state ->
                    state.copy(
                        pending = request?.let { PendingApproval(it.action, it.needsNotifications) }
                    )
                }
            }
        }
    }

    fun onEvent(event: AssistantEvent) {
        when (event) {
            is AssistantEvent.DraftChanged -> {
                _uiState.update { it.copy(draft = event.draft) }
            }
            is AssistantEvent.Send -> {
                handleSend()
            }
            is AssistantEvent.Allow -> {
                handleAllow(event.canNotify)
            }
            is AssistantEvent.Deny -> {
                handleDeny()
            }
            is AssistantEvent.NotificationResult -> {
                handleNotificationResult(event.granted)
            }
        }
    }

    private fun handleSend() {
        val currentDraft = _uiState.value.draft
        if (currentDraft.isBlank() || _uiState.value.working) return

        val userText = currentDraft
        _uiState.update { state ->
            state.copy(
                draft = "",
                working = true,
                messages = state.messages + AssistantMessage.User(userText)
            )
        }

        viewModelScope.launch(ioDispatcher) {
            try {
                val reply = agentAssistant.ask(userText, runner)
                val newMessages = mutableListOf<AssistantMessage>()
                if (reply.steps.isNotEmpty()) {
                    newMessages.add(AssistantMessage.Steps(reply.steps))
                }
                if (reply.text != null || (reply.steps.isEmpty() && !reply.needsMoreSteps) || reply.sentCount > 0) {
                    newMessages.add(AssistantMessage.Assistant(reply.text, reply.sentCount))
                }
                if (reply.needsMoreSteps) {
                    newMessages.add(AssistantMessage.NeedsMoreSteps)
                }

                _uiState.update { state ->
                    state.copy(
                        working = false,
                        messages = state.messages + newMessages
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(working = false) }
                throw e
            } catch (_: AgentException) {
                _uiState.update { state ->
                    state.copy(
                        working = false,
                        messages = state.messages + AssistantMessage.Failed
                    )
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        working = false,
                        messages = state.messages + AssistantMessage.Failed
                    )
                }
            }
        }
    }

    private fun handleAllow(canNotify: Boolean) {
        val req = approvalGate.pending.value ?: return
        if (req.needsNotifications && !canNotify) {
            pendingNotificationReq = req
            _effects.trySend(AssistantEffect.RequestNotificationPermission)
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
