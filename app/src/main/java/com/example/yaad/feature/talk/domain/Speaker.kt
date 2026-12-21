package com.example.yaad.feature.talk.domain

enum class SpeakResult {
    Done,
    Interrupted,
    Unavailable
}

interface Speaker {
    suspend fun speak(text: String): SpeakResult
    fun stop()
}
