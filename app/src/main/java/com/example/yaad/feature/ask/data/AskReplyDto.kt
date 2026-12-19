package com.example.yaad.feature.ask.data

import com.example.yaad.feature.ask.domain.ModelCitation
import com.example.yaad.feature.ask.domain.ModelReply
import kotlinx.serialization.Serializable

@Serializable
data class AskCitationDto(
    val source: Int = 0,
    val quote: String = ""
)

@Serializable
data class AskReplyDto(
    val found: Boolean = false,
    val answer: String = "",
    val citations: List<AskCitationDto> = emptyList()
) {
    fun toModelReply(): ModelReply {
        return ModelReply(
            found = found,
            answer = answer,
            citations = citations.map {
                ModelCitation(
                    sourceNumber = it.source,
                    quote = it.quote
                )
            }
        )
    }
}
