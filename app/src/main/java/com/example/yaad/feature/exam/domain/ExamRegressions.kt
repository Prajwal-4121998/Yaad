package com.example.yaad.feature.exam.domain

fun regressions(history: List<RunRecord>, results: List<ExamResult>): List<ExamResult> {
    val baseline = history.lastOrNull { it.errors == 0 } ?: return emptyList()
    val passedIdsSet = baseline.passedIds.toSet()

    return results.filter { result ->
        result.verdict != GradeVerdict.PASS &&
        result.verdict != GradeVerdict.ERROR &&
        result.case.id in passedIdsSet
    }
}
