package com.example.yaad.feature.talk.domain

import com.example.yaad.feature.agent.domain.StopReason

interface SpokenLines {
    fun changes(count: Int): String
    fun stopped(reason: StopReason): String
}

fun SpokenReply.toSpeech(lines: SpokenLines): String {
    return when (this) {
        is SpokenReply.Answer -> {
            if (text.isBlank()) {
                lines.changes(changes)
            } else {
                "$text ${lines.changes(changes)}"
            }
        }
        is SpokenReply.Stopped -> lines.stopped(reason)
    }
}
