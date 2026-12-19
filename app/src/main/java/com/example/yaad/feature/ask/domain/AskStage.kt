package com.example.yaad.feature.ask.domain

sealed interface AskStage {
    data object Searching : AskStage
    data class Reading(val count: Int) : AskStage
}
