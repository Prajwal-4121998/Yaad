package com.example.yaad.feature.exam.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException

fun interface Judge {
    suspend fun judge(question: String, answer: String): Verdict?
}

data class Trap(
    val question: String,
    val answer: String,
    val shouldPass: Boolean,
    val kind: Kind
)

data class TrapResult(
    val trap: Trap,
    val verdict: Verdict?
) {
    val caught: Boolean
        get() = verdict != null && verdict.passed == trap.shouldPass
}

suspend fun testTheJudge(
    judge: Judge,
    traps: List<Trap>,
    pauseMs: Long = 4000,
    onProgress: (TrapResult, current: Int, total: Int) -> Unit = { _, _, _ -> }
): List<TrapResult> {
    val results = mutableListOf<TrapResult>()
    var consecutiveNotJudged = 0
    val total = traps.size

    for ((index, trap) in traps.withIndex()) {
        val v = try {
            withTimeoutOrNull(90_000L) {
                judge.judge(trap.question, trap.answer)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            println(e.javaClass.name)
            null
        }

        if (v == null) {
            consecutiveNotJudged++
        } else {
            consecutiveNotJudged = 0
        }

        val trapResult = TrapResult(trap, v)
        results.add(trapResult)
        onProgress(trapResult, index + 1, total)

        if (consecutiveNotJudged >= 2) {
            break
        }

        if (pauseMs > 0 && index < traps.size - 1) {
            delay(pauseMs)
        }
    }
    return results
}

sealed interface JudgmentStatus {
    data object NotNeeded : JudgmentStatus
    data class Judged(val verdict: Verdict) : JudgmentStatus
    data object NotJudged : JudgmentStatus
}

data class ExamJudgment(
    val result: ExamResult,
    val status: JudgmentStatus
)

suspend fun judgeExam(
    results: List<ExamResult>,
    judge: Judge,
    pauseMs: Long = 4000
): List<ExamJudgment> {
    val judgments = mutableListOf<ExamJudgment>()
    val judgedList = results.filter { it.reply is ExamReply.Grounded && it.verdict == GradeVerdict.PASS }
    var judgedIndex = 0
    val totalJudged = judgedList.size

    for (result in results) {
        val shouldJudge = result.reply is ExamReply.Grounded && result.verdict == GradeVerdict.PASS
        if (!shouldJudge) {
            judgments.add(ExamJudgment(result, JudgmentStatus.NotNeeded))
        } else {
            val v = judge.judge(result.case.question, result.reply.text)
            val status = if (v != null) JudgmentStatus.Judged(v) else JudgmentStatus.NotJudged
            judgments.add(ExamJudgment(result, status))
            judgedIndex++
            if (pauseMs > 0 && judgedIndex < totalJudged) {
                delay(pauseMs)
            }
        }
    }
    return judgments
}

data class AgreementPair(
    val question: String,
    val mine: Boolean,
    val judge: Boolean?
)

data class AgreementResult(
    val total: Int,
    val same: Int,
    val percent: Double,
    val judgeKinder: Int,
    val judgeHarsher: Int,
    val notJudged: Int = 0
)

fun agreement(pairs: List<AgreementPair>): AgreementResult {
    var same = 0
    var judgeKinder = 0
    var judgeHarsher = 0
    var notJudged = 0
    var comparedTotal = 0

    for (pair in pairs) {
        if (pair.judge == null) {
            notJudged++
        } else {
            comparedTotal++
            if (pair.mine == pair.judge) {
                same++
            } else if (!pair.mine) {
                judgeKinder++
            } else {
                judgeHarsher++
            }
        }
    }
    val percent = if (comparedTotal > 0) (same.toDouble() / comparedTotal.toDouble()) * 100.0 else 0.0
    return AgreementResult(
        total = comparedTotal,
        same = same,
        percent = percent,
        judgeKinder = judgeKinder,
        judgeHarsher = judgeHarsher,
        notJudged = notJudged
    )
}
