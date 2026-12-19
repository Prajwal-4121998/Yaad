package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.NoteHit
import com.example.yaad.feature.search.domain.SearchNotes

suspend fun gather(
    question: String,
    searchNotes: SearchNotes,
    noteRepository: NoteRepository,
    rules: GroundingRules = GroundingRules()
): List<AskSource> {
    val searchResult = searchNotes.search(question)
    val notesMap = noteRepository.getNotes().associateBy { it.id }

    val passingHits = mutableListOf<NoteHit>()
    for (hit in searchResult.hits) {
        val note = notesMap[hit.noteId] ?: continue
        val effectiveCosine = if (searchResult.meaningAvailable) hit.cosine else null
        val passesCosine = effectiveCosine != null && effectiveCosine >= rules.minCosine
        val passesWords = hit.wordCount >= rules.minWordHits

        if (passesCosine || passesWords) {
            passingHits.add(hit)
        }
    }

    val topHits = passingHits.take(AskDefaults.TOP_K)
    return topHits.mapIndexed { index, hit ->
        val note = notesMap[hit.noteId]!!
        AskSource(
            number = index + 1,
            note = note,
            text = hit.bestChunkText
        )
    }
}
