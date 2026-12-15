package com.example.yaad.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.yaad.feature.notes.ui.NotesRoute
import com.example.yaad.feature.snap.ui.ReviewRoute
import com.example.yaad.feature.snap.ui.SnapSheetRoute
import kotlinx.serialization.Serializable

interface NavKey

@Serializable
data object NotesKey : NavKey

@Serializable
data class ReviewKey(val photoUri: String) : NavKey

@Composable
fun AppNavigation() {
    val backStack = remember { mutableStateListOf<Any>(NotesKey) }
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        )
    ) { key ->
        when (key) {
            NotesKey -> NavEntry(key) { _ ->
                var showSheet by rememberSaveable { mutableStateOf(false) }
                NotesRoute(onSnapClick = { showSheet = true })
                if (showSheet) {
                    SnapSheetRoute(
                        onPhotoReady = { photoUri ->
                            showSheet = false
                            backStack.add(ReviewKey(photoUri))
                        },
                        onDismiss = {
                            showSheet = false
                        }
                    )
                }
            }
            is ReviewKey -> NavEntry(key) { _ ->
                ReviewRoute(
                    photoUri = key.photoUri,
                    onFinished = {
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
