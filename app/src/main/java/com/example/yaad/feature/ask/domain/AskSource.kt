package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.notes.domain.Note

data class AskSource(
    val number: Int,
    val note: Note,
    val text: String
)
