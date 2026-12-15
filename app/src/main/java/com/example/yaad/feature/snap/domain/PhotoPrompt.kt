package com.example.yaad.feature.snap.domain

import java.time.LocalDate

object PhotoPrompt {
    fun userText(today: LocalDate): String {
        return "Today is $today. Turn this photo into a note."
    }
}
