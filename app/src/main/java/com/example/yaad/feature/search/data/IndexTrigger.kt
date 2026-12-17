package com.example.yaad.feature.search.data

import com.example.yaad.core.common.ApplicationScope
import com.example.yaad.feature.notes.domain.NoteRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@Singleton
class IndexTrigger @Inject constructor(
    private val notesRepository: NoteRepository,
    private val scheduler: IndexScheduler,
    @ApplicationScope private val scope: CoroutineScope
) {
    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true

        scheduler.schedule()

        notesRepository.observeNotes()
            .debounce(1000L)
            .onEach {
                scheduler.schedule()
            }
            .launchIn(scope)
    }
}
