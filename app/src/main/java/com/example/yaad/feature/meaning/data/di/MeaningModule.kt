package com.example.yaad.feature.meaning.data.di

import com.example.yaad.feature.meaning.data.LiteRtTextEmbedder
import com.example.yaad.feature.meaning.domain.CompareTexts
import com.example.yaad.feature.meaning.domain.FindSimilarNotes
import com.example.yaad.feature.meaning.domain.TextEmbedder
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MeaningModule {

    @Binds
    @Singleton
    abstract fun bindTextEmbedder(
        impl: LiteRtTextEmbedder
    ): TextEmbedder

    companion object {
        @Provides
        @Singleton
        fun provideFindSimilarNotes(embedder: TextEmbedder): FindSimilarNotes {
            return FindSimilarNotes(embedder)
        }

        @Provides
        @Singleton
        fun provideCompareTexts(embedder: TextEmbedder): CompareTexts {
            return CompareTexts(embedder)
        }
    }
}
