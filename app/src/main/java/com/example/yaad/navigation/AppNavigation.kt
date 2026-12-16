package com.example.yaad.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.yaad.feature.meaning.ui.MeaningLabRoute
import com.example.yaad.feature.notes.ui.NoteDetailRoute
import com.example.yaad.feature.notes.ui.NotesRoute
import com.example.yaad.feature.snap.ui.ReviewRoute
import com.example.yaad.feature.snap.ui.SnapSheetRoute
import kotlinx.serialization.Serializable

@Serializable
data object NotesKey : NavKey

@Serializable
data class ReviewKey(val photoUri: String) : NavKey

@Serializable
data class NoteDetailKey(val noteId: Long) : NavKey

@Serializable
data object MeaningLabKey : NavKey

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(NotesKey)
    var showSnapSheet by rememberSaveable { mutableStateOf(false) }

    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        )
    ) { key ->
        when (key) {
            NotesKey -> NavEntry(key) { _ ->
                NotesRoute(
                    onSnapClick = { showSnapSheet = true },
                    onNoteClick = { noteId -> backStack.add(NoteDetailKey(noteId)) },
                    onMeaningLabClick = { backStack.add(MeaningLabKey) }
                )
                if (showSnapSheet) {
                    SnapSheetRoute(
                        onPhotoReady = { photoUri ->
                            backStack.add(ReviewKey(photoUri))
                            showSnapSheet = false
                        },
                        onDismiss = {
                            showSnapSheet = false
                        }
                    )
                }
            }
            is ReviewKey -> NavEntry(key) { _ ->
                ReviewRoute(
                    photoUri = key.photoUri,
                    onFinished = { retake ->
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                        if (retake) {
                            showSnapSheet = true
                        }
                    }
                )
            }
            is NoteDetailKey -> NavEntry(key) { _ ->
                NoteDetailRoute(
                    onBackClick = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    },
                    onSimilarNoteClick = { similarNoteId ->
                        backStack.add(NoteDetailKey(similarNoteId))
                    }
                )
            }
            MeaningLabKey -> NavEntry(key) { _ ->
                MeaningLabRoute(
                    onBackClick = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                )
            }
            else -> error("Unknown key: $key")
        }
    }
}
