package com.example.yaad.feature.exam.data.di

import com.example.yaad.feature.exam.data.ExamHistoryImpl
import com.example.yaad.feature.exam.data.ExamRunnerImpl
import com.example.yaad.feature.exam.domain.ExamHistory
import com.example.yaad.feature.exam.domain.ExamRunner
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
    abstract fun bindExamRunner(
        impl: ExamRunnerImpl
    ): ExamRunner

    @Binds
    @Singleton
    abstract fun bindExamHistory(
        impl: ExamHistoryImpl
    ): ExamHistory

    companion object {
        @Provides
        @Singleton
        fun provideTimeSource(): TimeSource = TimeSource.Monotonic
    }
}
