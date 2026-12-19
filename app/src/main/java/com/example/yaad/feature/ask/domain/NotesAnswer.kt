package com.example.yaad.feature.ask.domain

enum class Reason {
    NoCloseNote,
    ModelSaidNo,
    UnverifiedAnswer
}

data class AskCitation(
    val source: AskSource,
    val quote: String
)

sealed interface NotesAnswer {
    data class Grounded(
        val text: String,
        val citations: List<AskCitation>
    ) : NotesAnswer

    data class NotInNotes(
        val reason: Reason
    ) : NotesAnswer
}
