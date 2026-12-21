package com.example.yaad.feature.talk.domain

import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpokenReplyTest {

    private val dummyAction = ToolAction.Search("test")

    @Test
    fun emptyListReturnsNull() {
        assertNull(spokenReply(emptyList()))
    }

    @Test
    fun resultStepsAloneReturnsNull() {
        val steps = listOf(
            Step.Calling(dummyAction),
            Step.Result(dummyAction, ToolOutcome.Done, true)
        )
        assertNull(spokenReply(steps))
    }

    @Test
    fun answerWithZeroChanges() {
        val steps = listOf(
            Step.Answer("Hello", emptyList(), 100)
        )
        val reply = spokenReply(steps) as SpokenReply.Answer
        assertEquals("Hello", reply.text)
        assertEquals(0, reply.changes)
    }

    @Test
    fun answerWithTwoRealChanges() {
        val steps = listOf(
            Step.Result(dummyAction, ToolOutcome.Done, true),
            Step.Result(dummyAction, ToolOutcome.Done, true),
            Step.Answer("Done two", emptyList(), 100)
        )
        val reply = spokenReply(steps) as SpokenReply.Answer
        assertEquals("Done two", reply.text)
        assertEquals(2, reply.changes)
    }

    @Test
    fun refusedWriteResultsInZeroChanges() {
        val steps = listOf(
            Step.Result(dummyAction, ToolOutcome.Denied, false),
            Step.Answer("Done", emptyList(), 100)
        )
        val reply = spokenReply(steps) as SpokenReply.Answer
        assertEquals("Done", reply.text)
        assertEquals(0, reply.changes)
    }

    @Test
    fun stoppedWithEachStopReason() {
        val reasons = listOf(
            StopReason.MaxSteps,
            StopReason.TokenLimit,
            StopReason.Stuck,
            StopReason.TooManyChanges,
            StopReason.ModelUnavailable
        )
        for (reason in reasons) {
            val steps = listOf(
                Step.Stopped(reason, emptyList(), 100)
            )
            val reply = spokenReply(steps) as SpokenReply.Stopped
            assertEquals(reason, reply.reason)
        }
    }
}
