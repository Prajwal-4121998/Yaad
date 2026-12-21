package com.example.yaad.feature.talk.domain

interface VoiceConsent {
    suspend fun isGiven(): Boolean
    suspend fun give()
}
