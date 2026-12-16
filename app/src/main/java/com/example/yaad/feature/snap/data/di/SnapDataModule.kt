package com.example.yaad.feature.snap.data.di

import com.example.yaad.feature.snap.data.FirebasePhotoModel
import com.example.yaad.feature.snap.data.GeminiPhotoReader
import com.example.yaad.feature.snap.data.PhotoModel
import com.example.yaad.feature.snap.data.PhotoSizeBenchmark
import com.example.yaad.feature.snap.domain.PhotoReader
import com.example.yaad.feature.snap.domain.SizeBenchmark
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SnapDataModule {

    @Binds
    @Singleton
    abstract fun bindPhotoReader(
        impl: GeminiPhotoReader
    ): PhotoReader

    @Binds
    @Singleton
    abstract fun bindPhotoModel(
        impl: FirebasePhotoModel
    ): PhotoModel

    @Binds
    @Singleton
    abstract fun bindSizeBenchmark(
        impl: PhotoSizeBenchmark
    ): SizeBenchmark
}
