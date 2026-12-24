package com.example.yaad.feature.exam.domain

sealed interface ExamReply {
    data class Grounded(
        val text: String,
        val citedTitles: List<String>,
        val sentCount: Int
    ) : ExamReply

    data class Refused(
        val sentCount: Int
    ) : ExamReply

    object Failed : ExamReply
}
