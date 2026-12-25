package com.example.yaad.feature.exam.data.di

import com.example.yaad.feature.exam.data.ExamHistoryImpl
import com.example.yaad.feature.exam.data.ExamResultsHolderImpl
import com.example.yaad.feature.exam.data.GeminiJudge
import com.example.yaad.feature.exam.domain.ExamHistory
import com.example.yaad.feature.exam.domain.ExamResultsHolder
import com.example.yaad.feature.exam.domain.Judge
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
abstract class ExamDataModule {

    @Binds
    @Singleton
    abstract fun bindExamHistory(
        impl: ExamHistoryImpl
    ): ExamHistory

    @Binds
    @Singleton
    abstract fun bindExamResultsHolder(
        impl: ExamResultsHolderImpl
    ): ExamResultsHolder

    @Binds
    @Singleton
    abstract fun bindJudge(
        impl: GeminiJudge
    ): Judge

    companion object {
        @Provides
        @Singleton
        fun provideTimeSource(): TimeSource = TimeSource.Monotonic
    }
}
