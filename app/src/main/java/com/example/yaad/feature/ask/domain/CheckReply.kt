package com.example.yaad.feature.ask.domain

fun plain(text: String): String {
    return text.lowercase()
        .replace(Regex("[^\\p{L}\\p{M}\\p{N}]"), "")
}

fun checkReply(reply: ModelReply, sources: List<AskSource>): NotesAnswer {
    if (!reply.found) {
        return NotesAnswer.NotInNotes(Reason.ModelSaidNo)
    }

    val sourcesByNumber = sources.associateBy { it.number }
    val validCitations = mutableListOf<AskCitation>()

    for (modelCitation in reply.citations) {
        val source = sourcesByNumber[modelCitation.sourceNumber] ?: continue
        val sourceCombined = "${source.note.title} ${source.note.date?.toString() ?: ""} ${source.text}"
        val plainSource = plain(sourceCombined)
        val plainQuote = plain(modelCitation.quote)

        if (plainQuote.isNotBlank() && plainSource.contains(plainQuote)) {
            validCitations.add(AskCitation(source = source, quote = modelCitation.quote))
        }
    }

    if (validCitations.isEmpty()) {
        return NotesAnswer.NotInNotes(Reason.UnverifiedAnswer)
    }

    return NotesAnswer.Grounded(text = reply.answer, citations = validCitations)
}
