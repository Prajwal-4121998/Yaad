package com.example.yaad.feature.ask.domain

interface NotesAsker {
    suspend fun ask(question: String, onStage: (AskStage) -> Unit): AskResult
}

data class AskResult(
    val answer: NotesAnswer,
    val sentCount: Int
)
