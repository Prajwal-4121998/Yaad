package com.example.yaad.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.yaad.core.common.ApplicationScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.notes.domain.NoteRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SeedNotesReceiver : BroadcastReceiver() {

    @Inject
    lateinit var noteRepository: NoteRepository

    @Inject
    lateinit var clock: Clock

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                val existingNotes = noteRepository.getNotes()
                val existingTitles = existingNotes.map { it.title }.toSet()

                var seeded = 0
                var skipped = 0

                for (sample in sampleNotes) {
                    if (existingTitles.contains(sample.title)) {
                        skipped++
                    } else {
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
                }
                Log.d("YaadSeed", "seeded=$seeded skipped=$skipped")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Do not log titles or text
            } finally {
                pendingResult.finish()
            }
        }
    }
}
