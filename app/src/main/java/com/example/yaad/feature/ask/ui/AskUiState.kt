package com.example.yaad.feature.ask.ui

import com.example.yaad.feature.ask.domain.AskCitation
import com.example.yaad.feature.ask.domain.AskStage
import com.example.yaad.feature.ask.domain.Reason

data class AskUiState(
    val turns: List<AskTurn> = emptyList(),
    val draft: String = ""
)

data class AskTurn(
    val id: String,
    val question: String,
    val status: Status
) {
    sealed interface Status {
        data class Working(val stage: AskStage) : Status
        data class Grounded(
            val text: String,
            val citations: List<AskCitation>,
            val sentCount: Int
        ) : Status
        data class NotInNotes(
            val reason: Reason,
            val sentCount: Int
        ) : Status
        data class Failed(
            val retryable: Boolean
        ) : Status
    }
}

sealed interface AskEvent {
    data class DraftChanged(val draft: String) : AskEvent
    data class ExampleChosen(val text: String) : AskEvent
    data object Send : AskEvent
    data class Retry(val turnId: String) : AskEvent
    data class OpenSource(val turnId: String, val citationIndex: Int) : AskEvent
    data class SearchInstead(val turnId: String) : AskEvent
}

sealed interface AskEffect {
    data class OpenNote(val noteId: Long, val quote: String) : AskEffect
    data class OpenSearch(val query: String) : AskEffect
}
