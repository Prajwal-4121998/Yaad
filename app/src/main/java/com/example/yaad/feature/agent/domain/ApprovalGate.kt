package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ApprovalRequest(
    val action: ToolAction,
    val needsNotifications: Boolean,
    val answer: CompletableDeferred<ApprovalAnswer>
)

class ApprovalGate {
    private val _pending = MutableStateFlow<ApprovalRequest?>(null)
    val pending: StateFlow<ApprovalRequest?> = _pending.asStateFlow()

    suspend fun ask(action: ToolAction, needsNotifications: Boolean): ApprovalAnswer {
        val deferred = CompletableDeferred<ApprovalAnswer>()
        val request = ApprovalRequest(action, needsNotifications, deferred)
        _pending.value = request
        try {
            return deferred.await()
        } finally {
            _pending.value = null
        }
    }
}
