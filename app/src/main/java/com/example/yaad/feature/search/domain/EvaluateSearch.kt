package com.example.yaad.feature.search.domain

import com.example.yaad.core.common.MonotonicTimeSource
import javax.inject.Inject

data class EvaluationFailure(
    val question: String,
    val expectedNoteId: Long,
    val topNoteId: Long?
)

data class EvaluationResult(
    val mode: SearchMode,
    val foundCount: Int,
    val total: Int,
    val recallAt5: Float,
    val averageMillis: Double,
    val failures: List<EvaluationFailure>
)

class EvaluateSearch @Inject constructor(
    private val timeSource: MonotonicTimeSource
) {
    suspend operator fun invoke(
        probes: List<Probe>,
        search: suspend (String, SearchMode) -> List<NoteHit>
    ): Map<SearchMode, EvaluationResult> {
        val modes = SearchMode.values()
        val results = mutableMapOf<SearchMode, EvaluationResult>()

        for (mode in modes) {
            val warmupQuery = probes.firstOrNull()?.question ?: "warmup"
            try {
                search(warmupQuery, mode)
            } catch (_: Exception) {
                // Ignore warmup errors
            }

            val total = probes.size
            if (total == 0) {
                results[mode] = EvaluationResult(
                    mode = mode,
                    foundCount = 0,
                    total = 0,
                    recallAt5 = 0f,
                    averageMillis = 0.0,
                    failures = emptyList()
                )
                continue
            }

            var foundCount = 0
            var totalDurationNanos = 0L
            val failures = mutableListOf<EvaluationFailure>()

            for (probe in probes) {
                val startNanos = timeSource.nanoTime()
                val hits = try {
                    search(probe.question, mode)
                } catch (_: Exception) {
                    emptyList()
                }
                val endNanos = timeSource.nanoTime()
                totalDurationNanos += (endNanos - startNanos)

                val top5NoteIds = hits.take(5).map { it.noteId }
                val topNoteId = hits.firstOrNull()?.noteId

                if (probe.noteId in top5NoteIds) {
                    foundCount++
                } else {
                    failures.add(
                        EvaluationFailure(
                            question = probe.question,
                            expectedNoteId = probe.noteId,
                            topNoteId = topNoteId
                        )
                    )
                }
            }

            val recallAt5 = foundCount.toFloat() / total.toFloat()
            val averageMillis = (totalDurationNanos.toDouble() / 1_000_000.0) / total.toDouble()

            results[mode] = EvaluationResult(
                mode = mode,
                foundCount = foundCount,
                total = total,
                recallAt5 = recallAt5,
                averageMillis = averageMillis,
                failures = failures
            )
        }

        return results
    }
}
