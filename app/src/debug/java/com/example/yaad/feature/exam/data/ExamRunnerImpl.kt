package com.example.yaad.feature.exam.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.yaad.core.common.GeminiModels
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.ask.domain.AskDefaults
import com.example.yaad.feature.ask.domain.GroundingRules
import com.example.yaad.feature.ask.domain.NotesAnswer
import com.example.yaad.feature.ask.domain.NotesAnswerer
import com.example.yaad.feature.ask.domain.RagNotesAsker
import com.example.yaad.feature.exam.domain.ExamNotes
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamRunner
import com.example.yaad.feature.meaning.data.ModelFileProvider
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.notes.data.NoteDatabase
import com.example.yaad.feature.notes.data.NoteRepositoryImpl
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.search.data.InMemoryChunkSettingsSource
import com.example.yaad.feature.search.data.RoomChunkStore
import com.example.yaad.feature.search.data.db.IndexDb
import com.example.yaad.feature.search.domain.NoteIndexer
import com.example.yaad.feature.search.domain.SearchNotes
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher

@Singleton
class ExamRunnerImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val embedder: TextEmbedder,
    private val answerer: NotesAnswerer,
    private val modelFileProvider: ModelFileProvider,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ExamRunner {

    override val settings: String =
        "${GeminiModels.FLASH_LITE}, minCosine=${AskDefaults.MIN_COSINE}, k=${AskDefaults.TOP_K}"

    override suspend fun <T> withNotebook(
        block: suspend (ask: suspend (String) -> ExamReply) -> T
    ): T {
        val noteDb = Room.inMemoryDatabaseBuilder<NoteDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        val indexDb = Room.inMemoryDatabaseBuilder<IndexDb>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()

        try {
            val noteDao = noteDb.noteDao()
            val noteRepo = NoteRepositoryImpl(noteDao)
            val chunkDao = indexDb.chunkDao()
            val chunkStore = RoomChunkStore(chunkDao, modelFileProvider, ioDispatcher)
            val settingsSource = InMemoryChunkSettingsSource()
            val indexer = NoteIndexer(embedder, chunkStore, noteRepo, settingsSource, ioDispatcher)
            val searchNotes = SearchNotes(embedder, chunkStore, noteRepo, settingsSource, ioDispatcher)
            val asker = RagNotesAsker(searchNotes, noteRepo, answerer, GroundingRules())

            for (examNote in ExamNotes.notes) {
                val note = Note(
                    id = 0,
                    kind = NoteKind.OTHER,
                    title = examNote.title,
                    text = examNote.text,
                    date = examNote.date?.let { LocalDate.parse(it) },
                    amount = examNote.amount,
                    todos = emptyList(),
                    photoPath = null,
                    createdAt = Instant.now()
                )
                noteRepo.save(note)
            }

            var indexingFailed = false
            try {
                val indexResult = indexer.catchUp()
                if (indexResult.modelMissing || indexResult.failed > 0) {
                    indexingFailed = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                indexingFailed = true
            }

            val askLambda: suspend (String) -> ExamReply = { question ->
                if (indexingFailed) {
                    ExamReply.Failed
                } else {
                    try {
                        val result = asker.ask(question, onStage = {})
                        when (val answer = result.answer) {
                            is NotesAnswer.Grounded -> ExamReply.Grounded(
                                text = answer.text,
                                citedTitles = answer.citations.map { it.source.note.title },
                                sentCount = result.sentCount
                            )
                            is NotesAnswer.NotInNotes -> ExamReply.Refused(
                                sentCount = result.sentCount
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        ExamReply.Failed
                    }
                }
            }

            return block(askLambda)
        } finally {
            noteDb.close()
            indexDb.close()
        }
    }
}
