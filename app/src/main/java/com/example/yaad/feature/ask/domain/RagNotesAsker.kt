package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.SearchNotes
import kotlin.coroutines.cancellation.CancellationException

class RagNotesAsker(
    private val searchNotes: SearchNotes,
    private val noteRepository: NoteRepository,
    private val answerer: NotesAnswerer,
    private val rules: GroundingRules = GroundingRules()
) : NotesAsker {
    override suspend fun ask(question: String, onStage: (AskStage) -> Unit): AskResult {
        onStage(AskStage.Searching)
        val sources = gather(question, searchNotes, noteRepository, rules)
        if (sources.isEmpty()) {
            return AskResult(
                answer = NotesAnswer.NotInNotes(Reason.NoCloseNote),
                sentCount = 0
            )
        }

        onStage(AskStage.Reading(sources.size))
        val reply = try {
            answerer.answer(question, sources)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (e is AskException) {
                throw e
            }
            throw AskException(retryable = true, cause = e)
        }

        val answer = checkReply(reply, sources)
        return AskResult(
            answer = answer,
            sentCount = sources.size
        )
    }
}
