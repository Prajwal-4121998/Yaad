package com.example.yaad.feature.notes.data.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.yaad.feature.notes.data.NoteDao
import com.example.yaad.feature.notes.data.NoteDatabase
import com.example.yaad.feature.notes.data.NoteRepositoryImpl
import com.example.yaad.feature.notes.domain.NoteRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotesDataModule {

    @Binds
    @Singleton
    abstract fun bindNoteRepository(
        impl: NoteRepositoryImpl
    ): NoteRepository

    companion object {
        @Provides
        @Singleton
        fun provideNoteDatabase(
            @ApplicationContext context: Context
        ): NoteDatabase {
            val dbFile = context.getDatabasePath("yaad.db")
            return Room.databaseBuilder<NoteDatabase>(
                context = context,
                name = dbFile.absolutePath
            )
                .setDriver(AndroidSQLiteDriver())
                .build()
        }

        @Provides
        fun provideNoteDao(database: NoteDatabase): NoteDao {
            return database.noteDao()
        }
    }
}
