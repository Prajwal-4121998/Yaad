package com.example.yaad.debug

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.util.Log
import com.example.yaad.core.common.ApplicationScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.notes.domain.NoteRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class DebugAutoSeederProvider : ContentProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DebugSeederEntryPoint {
        fun noteRepository(): NoteRepository
        fun clock(): Clock
        @ApplicationScope
        fun applicationScope(): CoroutineScope
        @IoDispatcher
        fun ioDispatcher(): CoroutineDispatcher
    }

    override fun onCreate(): Boolean {
        val appContext = context?.applicationContext ?: return true
        val entryPoint = EntryPointAccessors.fromApplication(appContext, DebugSeederEntryPoint::class.java)
        val noteRepository = entryPoint.noteRepository()
        val clock = entryPoint.clock()
        val applicationScope = entryPoint.applicationScope()
        val ioDispatcher = entryPoint.ioDispatcher()

        applicationScope.launch(ioDispatcher) {
            try {
                val existingNotes = noteRepository.getNotes()
                if (existingNotes.isEmpty()) {
                    var seeded = 0

                    for (sample in sampleNotes) {
                        val note = Note(
                            id = 0L,
                            kind = NoteKind.OTHER,
                            title = sample.title,
                            text = sample.text,
                            date = null,
                            amount = null,
                            todos = emptyList(),
                            photoPath = null,
                            createdAt = clock.instant()
                        )
                        noteRepository.save(note)
                        seeded++
                    }
                    Log.d("YaadSeed", "Auto-seeded notes: seeded=$seeded")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore
            }
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
