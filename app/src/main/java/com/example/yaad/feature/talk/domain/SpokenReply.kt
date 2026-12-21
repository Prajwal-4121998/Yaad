package com.example.yaad.feature.talk.domain

import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.realChanges

sealed interface SpokenReply {
    data class Answer(val text: String, val changes: Int) : SpokenReply
    data class Stopped(val reason: StopReason) : SpokenReply
}

fun spokenReply(steps: List<Step>): SpokenReply? {
    val lastStep = steps.lastOrNull() ?: return null
    val changes = realChanges(steps).size
    return when (lastStep) {
        is Step.Answer -> {
            val text = lastStep.text ?: ""
            SpokenReply.Answer(text = text, changes = changes)
        }
        is Step.Stopped -> {
            SpokenReply.Stopped(reason = lastStep.reason)
        }
        else -> null
    }
}
