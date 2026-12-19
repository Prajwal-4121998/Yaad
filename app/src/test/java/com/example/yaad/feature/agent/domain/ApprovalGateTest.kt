package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ApprovalGateTest {

    @Test
    fun approvalGateAllowAndPendingCleared() = runTest {
        val gate = ApprovalGate()
        assertNull(gate.pending.value)

        val action = ToolAction.AddTask("Task", null)
        val job = backgroundScope.launch {
            val answer = gate.ask(action, needsNotifications = false)
            assertEquals(ApprovalAnswer.Allow, answer)
        }

        yield()

        val request = gate.pending.value
        assertNotNull(request)
        assertEquals(action, request?.action)

        request?.answer?.complete(ApprovalAnswer.Allow)
        job.join()

        assertNull(gate.pending.value)
    }

    @Test
    fun approvalGateDenyAndPendingCleared() = runTest {
        val gate = ApprovalGate()
        val action = ToolAction.AddTask("Task", null)
        val job = backgroundScope.launch {
            val answer = gate.ask(action, needsNotifications = true)
            assertEquals(ApprovalAnswer.Deny, answer)
        }

        yield()

        val request = gate.pending.value
        assertNotNull(request)

        request?.answer?.complete(ApprovalAnswer.Deny)
        job.join()

        assertNull(gate.pending.value)
    }
}
