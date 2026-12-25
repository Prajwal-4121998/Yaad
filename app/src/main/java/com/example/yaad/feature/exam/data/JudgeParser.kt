package com.example.yaad.feature.exam.data

import com.example.yaad.feature.exam.domain.Verdict
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class JudgeReplyDto(
    val reason: String? = null,
    val faithful: Boolean? = null,
    val answersIt: Boolean? = null,
    val clear: Boolean? = null
)

private val jsonParser = Json { ignoreUnknownKeys = true }

fun parseJudgeReply(json: String): Verdict? {
    if (json.isBlank()) return null
    return try {
        val dto = jsonParser.decodeFromString<JudgeReplyDto>(json)
        val reason = dto.reason ?: return null
        val faithful = dto.faithful ?: return null
        val answersIt = dto.answersIt ?: return null
        val clear = dto.clear ?: return null
        Verdict(
            reason = reason,
            faithful = faithful,
            answersIt = answersIt,
            clear = clear
        )
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }
}
