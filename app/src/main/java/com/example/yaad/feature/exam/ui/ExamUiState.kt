package com.example.yaad.feature.exam.ui

import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.ReportCard
import com.example.yaad.feature.exam.domain.RunRecord

data class ExamProgress(
    val done: Int,
    val total: Int
)

enum class ExamProblem {
    CRASH
}

data class ExamUiState(
    val label: String = "",
    val progress: ExamProgress? = null,
    val report: ReportCard? = null,
    val results: List<ExamResult> = emptyList(),
    val regressionList: List<ExamResult> = emptyList(),
    val history: List<RunRecord> = emptyList(),
    val expandedId: String? = null,
    val problem: ExamProblem? = null
)

sealed interface ExamEvent {
    data class LabelChanged(val label: String) : ExamEvent
    object RunTapped : ExamEvent
    data class RowTapped(val id: String) : ExamEvent
}
