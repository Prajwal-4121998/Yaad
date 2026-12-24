package com.example.yaad.wiring.exam

import com.example.yaad.feature.exam.domain.ExamRunner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ExamWiringModule {

    @Binds
    @Singleton
    abstract fun bindExamRunner(
        impl: ExamRunnerImpl
    ): ExamRunner
}
