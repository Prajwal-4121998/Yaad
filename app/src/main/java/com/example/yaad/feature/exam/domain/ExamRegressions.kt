package com.example.yaad.feature.exam.domain

fun regressions(history: List<RunRecord>, results: List<ExamResult>): List<ExamResult> {
    val baseline = history.lastOrNull { it.errors == 0 } ?: return emptyList()
    val passedIdsSet = baseline.passedIds.toSet()

    return results.filter { result ->
        result.verdict != Verdict.PASS &&
        result.verdict != Verdict.ERROR &&
        result.case.id in passedIdsSet
    }
}
