package com.example.yaad.feature.exam.domain

data class GradeResult(
    val verdict: Verdict,
    val missingWords: List<String>
)
