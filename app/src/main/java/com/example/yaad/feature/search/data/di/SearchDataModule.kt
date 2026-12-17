package com.example.yaad.feature.search.data.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.yaad.core.common.MonotonicTimeSource
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.data.FileProbeStore
import com.example.yaad.feature.search.data.InMemoryChunkSettingsSource
import com.example.yaad.feature.search.data.IndexScheduler
import com.example.yaad.feature.search.data.RoomChunkStore
import com.example.yaad.feature.search.data.WorkManagerIndexStatus
import com.example.yaad.feature.search.data.db.ChunkDao
import com.example.yaad.feature.search.data.db.IndexDb
import com.example.yaad.feature.search.domain.ChunkReader
import com.example.yaad.feature.search.domain.ChunkSettingsSource
import com.example.yaad.feature.search.domain.ChunkStore
import com.example.yaad.feature.search.domain.ChunkWriter
import com.example.yaad.feature.search.domain.IndexRequester
import com.example.yaad.feature.search.domain.IndexStatus
import com.example.yaad.feature.search.domain.NoteIndexer
import com.example.yaad.feature.search.domain.ProbeStore
import com.example.yaad.feature.search.domain.SearchNotes
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
abstract class SearchDataModule {

    @Binds
    @Singleton
    abstract fun bindChunkReader(impl: RoomChunkStore): ChunkReader

    @Binds
    @Singleton
    abstract fun bindChunkWriter(impl: RoomChunkStore): ChunkWriter

    @Binds
    @Singleton
    abstract fun bindChunkStore(impl: RoomChunkStore): ChunkStore

    @Binds
    @Singleton
    abstract fun bindChunkSettingsSource(impl: InMemoryChunkSettingsSource): ChunkSettingsSource

    @Binds
    @Singleton
    abstract fun bindIndexStatus(impl: WorkManagerIndexStatus): IndexStatus

    @Binds
    @Singleton
    abstract fun bindIndexRequester(impl: IndexScheduler): IndexRequester

    @Binds
    @Singleton
    abstract fun bindProbeStore(impl: FileProbeStore): ProbeStore

    companion object {
        @Provides
        @Singleton
        fun provideMonotonicTimeSource(): MonotonicTimeSource = object : MonotonicTimeSource {
            override fun nanoTime(): Long = System.nanoTime()
        }

        @Provides
        @Singleton
        fun provideIndexDb(
            @ApplicationContext context: Context
        ): IndexDb {
            val dbFile = context.getDatabasePath("index.db")
            return Room.databaseBuilder<IndexDb>(
                context = context,
                name = dbFile.absolutePath
            )
                .setDriver(AndroidSQLiteDriver())
                .build()
        }

        @Provides
        fun provideChunkDao(database: IndexDb): ChunkDao = database.chunkDao()

        @Provides
        @Singleton
        fun provideNoteIndexer(
            embedder: TextEmbedder,
            store: ChunkStore,
            notes: NoteRepository,
            settingsSource: ChunkSettingsSource,
            @IoDispatcher dispatcher: CoroutineDispatcher
        ): NoteIndexer = NoteIndexer(embedder, store, notes, settingsSource, dispatcher)

        @Provides
        @Singleton
        fun provideSearchNotes(
            embedder: TextEmbedder,
            store: ChunkStore,
            notes: NoteRepository,
            settingsSource: ChunkSettingsSource,
            @IoDispatcher dispatcher: CoroutineDispatcher
        ): SearchNotes = SearchNotes(embedder, store, notes, settingsSource, dispatcher)
    }
}
