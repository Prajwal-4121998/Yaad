package com.example.yaad.feature.exam.data

import com.example.yaad.feature.exam.domain.ExamNote
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class JudgePromptTest {

    @Test
    fun buildJudgePromptFormatsNotesQuestionAndAnswer() = runTest {
        val testNotes = listOf(
            ExamNote(
                title = "Electricity bill",
                text = "BESCOM electricity bill. Amount due Rs 1840.",
                date = "2026-12-18",
                amount = 1840.0
            ),
            ExamNote(
                title = "Groceries",
                text = "Buy milk and eggs.",
                date = null,
                amount = null
            )
        )

        val prompt = buildJudgePrompt(
            question = "What is the electricity bill amount?",
            answer = "The amount due is Rs 1840.",
            notes = testNotes
        )

        assertTrue(prompt.contains("NOTES:"))
        assertTrue(prompt.contains("Title: Electricity bill"))
        assertTrue(prompt.contains("Date: 2026-12-18"))
        assertTrue(prompt.contains("Text: BESCOM electricity bill. Amount due Rs 1840."))

        assertTrue(prompt.contains("Title: Groceries"))
        assertTrue(prompt.contains("Date: no date"))
        assertTrue(prompt.contains("Text: Buy milk and eggs."))

        assertTrue(prompt.contains("QUESTION: What is the electricity bill amount?"))
        assertTrue(prompt.contains("ANSWER: The amount due is Rs 1840."))
    }
}
