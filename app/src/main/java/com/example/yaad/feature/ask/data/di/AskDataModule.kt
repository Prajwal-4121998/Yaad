package com.example.yaad.feature.ask.data.di

import com.example.yaad.feature.ask.data.GeminiNotesAnswerer
import com.example.yaad.feature.ask.domain.GroundingRules
import com.example.yaad.feature.ask.domain.NotesAnswerer
import com.example.yaad.feature.ask.domain.NotesAsker
import com.example.yaad.feature.ask.domain.RagNotesAsker
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.SearchNotes
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AskDataModule {

    @Binds
    @Singleton
    abstract fun bindNotesAnswerer(
        impl: GeminiNotesAnswerer
    ): NotesAnswerer

    companion object {
        @Provides
        @Singleton
        fun provideGroundingRules(): GroundingRules = GroundingRules()

        @Provides
        @Singleton
        fun provideNotesAsker(
            searchNotes: SearchNotes,
            noteRepository: NoteRepository,
            answerer: NotesAnswerer,
            rules: GroundingRules
        ): NotesAsker = RagNotesAsker(
            searchNotes = searchNotes,
            noteRepository = noteRepository,
            answerer = answerer,
            rules = rules
        )
    }
}
