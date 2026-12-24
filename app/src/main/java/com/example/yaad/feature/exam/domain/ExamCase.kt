package com.example.yaad.feature.exam.domain

data class ExamCase(
    val id: String,
    val question: String,
    val kind: Kind,
    val mustSay: List<String>,
    val cite: String?
)
