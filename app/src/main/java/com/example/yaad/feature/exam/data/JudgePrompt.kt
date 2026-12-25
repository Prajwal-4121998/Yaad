package com.example.yaad.feature.exam.data

import com.example.yaad.feature.exam.domain.ExamNote
import com.example.yaad.feature.exam.domain.ExamNotes

fun buildJudgePrompt(
    question: String,
    answer: String,
    notes: List<ExamNote> = ExamNotes.notes
): String {
    val notesText = notes.joinToString("\n\n") { note ->
        val dateStr = note.date ?: "no date"
        "Title: ${note.title}\nDate: $dateStr\nText: ${note.text}"
    }
    return "NOTES:\n$notesText\n\nQUESTION: $question\n\nANSWER: $answer"
}
