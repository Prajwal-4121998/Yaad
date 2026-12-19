package com.example.yaad.feature.agent.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun LocalDate.toFormattedTaskDateString(): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    return this.format(formatter)
}
