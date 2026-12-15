package com.example.yaad.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.yaad.feature.notes.ui.NotesRoute
import kotlinx.serialization.Serializable

interface NavKey

@Serializable
data object NotesKey : NavKey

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
                NotesRoute(onSnapClick = {})
            }
            else -> error("Unknown key: $key")
        }
    }
}
