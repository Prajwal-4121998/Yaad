package com.example.yaad.feature.agent.data

import com.example.yaad.feature.agent.domain.FoundNotes
import com.example.yaad.feature.agent.domain.NoteFinder
import com.example.yaad.feature.ask.domain.GroundingRules
import com.example.yaad.feature.ask.domain.gather
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.SearchNotes
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteFinderAdapter @Inject constructor(
    private val searchNotes: SearchNotes,
    private val noteRepository: NoteRepository,
    private val groundingRules: GroundingRules
) : NoteFinder {
    override suspend fun find(query: String): FoundNotes {
        val sources = gather(
            question = query,
            searchNotes = searchNotes,
            noteRepository = noteRepository,
            rules = groundingRules
        ).take(5)
        return FoundNotes(sources = sources)
    }
}
