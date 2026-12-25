package com.example.yaad.feature.exam.domain

data class GradeResult(
    val verdict: GradeVerdict,
    val missingWords: List<String>
)
