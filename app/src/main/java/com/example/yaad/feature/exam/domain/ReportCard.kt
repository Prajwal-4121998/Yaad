package com.example.yaad.feature.exam.domain

data class ReportCard(
    val label: String,
    val score: Int,
    val total: Int,
    val passedPerKind: Map<Kind, Pair<Int, Int>>,
    val medianMs: Long,
    val errors: Int,
    val failed: Int
)
