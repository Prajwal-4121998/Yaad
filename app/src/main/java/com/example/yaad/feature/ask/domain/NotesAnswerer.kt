package com.example.yaad.feature.ask.domain

interface NotesAnswerer {
    suspend fun answer(question: String, sources: List<AskSource>): ModelReply
}
