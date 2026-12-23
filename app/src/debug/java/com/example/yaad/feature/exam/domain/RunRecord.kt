package com.example.yaad.feature.exam.domain

data class RunRecord(
    val label: String,
    val time: Long,
    val score: Int,
    val total: Int,
    val errors: Int,
    val passedIds: List<String>,
    val settings: String
)
