package com.example.yaad.feature.exam.domain

import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource

suspend fun takeExam(
    cases: List<ExamCase>,
    ask: suspend (String) -> ExamReply,
    pauseMs: Long = 4000,
    timeSource: TimeSource = TimeSource.Monotonic,
    onProgress: (index: Int, total: Int) -> Unit = { _, _ -> }
): List<ExamResult> {
    val results = mutableListOf<ExamResult>()
    val total = cases.size

    for ((index, case) in cases.withIndex()) {
        onProgress(index + 1, total)

        val mark = timeSource.markNow()
        val reply = try {
            ask(case.question)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            ExamReply.Failed
        }
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val gradeResult = grade(case, reply)

        results.add(
            ExamResult(
                case = case,
                reply = reply,
                verdict = gradeResult.verdict,
                missingWords = gradeResult.missingWords,
                durationMs = elapsed
            )
        )

        if (pauseMs > 0 && index < total - 1) {
            delay(pauseMs)
        }
    }
    return results
}

fun buildReportCard(label: String, results: List<ExamResult>): ReportCard {
    val total = results.size
    val passed = results.count { it.verdict == GradeVerdict.PASS }
    val errors = results.count { it.verdict == GradeVerdict.ERROR }
    val failed = results.count { it.verdict != GradeVerdict.PASS }

    val passedPerKind = mutableMapOf<Kind, Pair<Int, Int>>()
    for (kind in Kind.entries) {
        val kindResults = results.filter { it.case.kind == kind }
        val kindTotal = kindResults.size
        val kindPassed = kindResults.count { it.verdict == GradeVerdict.PASS }
        passedPerKind[kind] = Pair(kindPassed, kindTotal)
    }

    val durations = results.map { it.durationMs }.sorted()
    val medianMs = if (durations.isEmpty()) 0L else {
        val mid = durations.size / 2
        if (durations.size % 2 == 0) {
            (durations[mid - 1] + durations[mid]) / 2
        } else {
            durations[mid]
        }
    }

    return ReportCard(
        label = label,
        score = passed,
        total = total,
        passedPerKind = passedPerKind,
        medianMs = medianMs,
        errors = errors,
        failed = failed
    )
}
