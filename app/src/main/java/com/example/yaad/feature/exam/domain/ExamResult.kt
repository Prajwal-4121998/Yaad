package com.example.yaad.feature.exam.domain

data class ExamResult(
    val case: ExamCase,
    val reply: ExamReply,
    val verdict: GradeVerdict,
    val missingWords: List<String>,
    val durationMs: Long
)
