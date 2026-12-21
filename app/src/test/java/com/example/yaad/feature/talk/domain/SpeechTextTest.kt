package com.example.yaad.feature.talk.domain

import com.example.yaad.feature.agent.domain.StopReason
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeSpokenLines : SpokenLines {
    override fun changes(count: Int): String {
        return when (count) {
            0 -> "I changed nothing."
            1 -> "I changed one thing."
            else -> "I changed $count things."
        }
    }

    override fun stopped(reason: StopReason): String {
        return when (reason) {
            StopReason.MaxSteps -> "Max steps reached."
            StopReason.TokenLimit -> "Token limit reached."
            StopReason.Stuck -> "Got stuck."
            StopReason.TooManyChanges -> "Too many changes."
            StopReason.ModelUnavailable -> "Model unavailable."
        }
    }
}

class SpeechTextTest {

    private val lines = FakeSpokenLines()

    @Test
    fun answerZeroChanges() {
        val reply = SpokenReply.Answer("Here are your notes.", 0)
        assertEquals("Here are your notes. I changed nothing.", reply.toSpeech(lines))
    }

    @Test
    fun answerOneChange() {
        val reply = SpokenReply.Answer("Done.", 1)
        assertEquals("Done. I changed one thing.", reply.toSpeech(lines))
    }

    @Test
    fun answerTwoChanges() {
        val reply = SpokenReply.Answer("All set.", 2)
        assertEquals("All set. I changed 2 things.", reply.toSpeech(lines))
    }

    @Test
    fun stoppedReasons() {
        assertEquals("Max steps reached.", SpokenReply.Stopped(StopReason.MaxSteps).toSpeech(lines))
        assertEquals("Token limit reached.", SpokenReply.Stopped(StopReason.TokenLimit).toSpeech(lines))
        assertEquals("Got stuck.", SpokenReply.Stopped(StopReason.Stuck).toSpeech(lines))
        assertEquals("Too many changes.", SpokenReply.Stopped(StopReason.TooManyChanges).toSpeech(lines))
        assertEquals("Model unavailable.", SpokenReply.Stopped(StopReason.ModelUnavailable).toSpeech(lines))
    }
}
