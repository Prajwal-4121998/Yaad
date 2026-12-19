package com.example.yaad.feature.ask.domain

fun buildPrompt(question: String, sources: List<AskSource>): String {
    val sourcesBuilder = StringBuilder()
    for (source in sources) {
        val dateStr = source.note.date?.toString() ?: "no date"
        sourcesBuilder.append("Source ${source.number}\n")
        sourcesBuilder.append("Title: ${source.note.title}\n")
        sourcesBuilder.append("Date: $dateStr\n")
        sourcesBuilder.append("Text: ${source.text}\n\n")
    }
    return "Sources:\n$sourcesBuilder\nQuestion: $question"
}
