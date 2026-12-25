package com.example.yaad.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.yaad.core.designsystem.components.YaadBottomBar
import com.example.yaad.core.designsystem.components.YaadTab
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.feature.agent.ui.AssistantRoute
import com.example.yaad.feature.agent.ui.GoalsRoute
import com.example.yaad.feature.agent.ui.TasksRoute
import com.example.yaad.feature.ask.ui.AskRoute
import com.example.yaad.feature.exam.ui.ExamRoute
import com.example.yaad.feature.meaning.ui.MeaningLabRoute
import com.example.yaad.feature.notes.ui.NoteDetailRoute
import com.example.yaad.feature.notes.ui.NotesRoute
import com.example.yaad.feature.search.ui.SearchRoute
import com.example.yaad.feature.search.ui.TestSearchRoute
import com.example.yaad.feature.snap.ui.ReviewRoute
import com.example.yaad.feature.snap.ui.SnapSheetRoute
import com.example.yaad.feature.talk.ui.TalkRoute
import kotlinx.serialization.Serializable

@Serializable
data object NotesKey : NavKey

@Serializable
data class ReviewKey(val photoUri: String) : NavKey

@Serializable
data class NoteDetailKey(val noteId: Long, val highlight: String = "") : NavKey

@Serializable
data object MeaningLabKey : NavKey

@Serializable
data class SearchKey(val query: String = "") : NavKey

@Serializable
data object TestSearchKey : NavKey

@Serializable
data object ExamKey : NavKey

@Serializable
data object AskKey : NavKey

@Serializable
data object AssistantKey : NavKey

@Serializable
data object TasksKey : NavKey

@Serializable
data object GoalsKey : NavKey

@Serializable
data object TalkKey : NavKey

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(NotesKey)
    var showSnapSheet by rememberSaveable { mutableStateOf(false) }

    val currentKey = backStack.lastOrNull() ?: NotesKey
    val isTopLevel = currentKey is NotesKey || currentKey is SearchKey || currentKey is AskKey || currentKey == AssistantKey || currentKey == TalkKey

    val selectedTab = when (currentKey) {
        is SearchKey -> YaadTab.SEARCH
        AskKey -> YaadTab.ASK
        AssistantKey -> YaadTab.ASSISTANT
        TalkKey -> YaadTab.TALK
        else -> YaadTab.NOTES
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isTopLevel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = Dimens.pageMargin)
                        .padding(top = Dimens.md, bottom = Dimens.xs),
                    contentAlignment = Alignment.Center
                ) {
                    YaadBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            when (tab) {
                                YaadTab.NOTES -> {
                                    if (currentKey !is NotesKey) {
                                        val notesIndex = backStack.indexOf(NotesKey)
                                        if (notesIndex != -1) {
                                            while (backStack.lastIndex > notesIndex) {
                                                backStack.removeAt(backStack.lastIndex)
                                            }
                                        } else {
                                            backStack.add(NotesKey)
                                        }
                                    }
                                }
                                YaadTab.SEARCH -> {
                                    if (currentKey !is SearchKey) {
                                        val existingIndex = backStack.indexOfFirst { it is SearchKey }
                                        if (existingIndex != -1) {
                                            val key = backStack.removeAt(existingIndex)
                                            backStack.add(key)
                                        } else {
                                            backStack.add(SearchKey())
                                        }
                                    }
                                }
                                YaadTab.ASK -> {
                                    if (currentKey != AskKey) {
                                        val existingIndex = backStack.indexOf(AskKey)
                                        if (existingIndex != -1) {
                                            val key = backStack.removeAt(existingIndex)
                                            backStack.add(key)
                                        } else {
                                            backStack.add(AskKey)
                                        }
                                    }
                                }
                                YaadTab.ASSISTANT -> {
                                    if (currentKey != AssistantKey) {
                                        val existingIndex = backStack.indexOf(AssistantKey)
                                        if (existingIndex != -1) {
                                            val key = backStack.removeAt(existingIndex)
                                            backStack.add(key)
                                        } else {
                                            backStack.add(AssistantKey)
                                        }
                                    }
                                }
                                YaadTab.TALK -> {
                                    if (currentKey != TalkKey) {
                                        val existingIndex = backStack.indexOf(TalkKey)
                                        if (existingIndex != -1) {
                                            val key = backStack.removeAt(existingIndex)
                                            backStack.add(key)
                                        } else {
                                            backStack.add(TalkKey)
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        val bottomPadding = if (isTopLevel) innerPadding.calculateBottomPadding() else Dimens.xs
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomPadding)
                .consumeWindowInsets(PaddingValues(bottom = bottomPadding))
        ) {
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
                            onNoteClick = { noteId -> backStack.add(NoteDetailKey(noteId = noteId)) },
                            onMeaningLabClick = { backStack.add(MeaningLabKey) },
                            onTestSearchClick = { backStack.add(TestSearchKey) },
                            onOpenExam = { backStack.add(ExamKey) }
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
                    ExamKey -> NavEntry(key) { _ ->
                        val context = LocalContext.current
                        val isDebug = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                        ExamRoute(
                            isDebug = isDebug,
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        )
                    }
                    AskKey -> NavEntry(key) { _ ->
                        AskRoute(
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
                            onNoteClick = { noteId, quote ->
                                backStack.add(NoteDetailKey(noteId = noteId, highlight = quote))
                            },
                            onSearchClick = { query ->
                                val existingIndex = backStack.indexOfFirst { it is SearchKey }
                                if (existingIndex != -1) {
                                    backStack.removeAt(existingIndex)
                                }
                                backStack.add(SearchKey(query = query))
                            }
                        )
                    }
                    AssistantKey -> NavEntry(key) { _ ->
                        AssistantRoute(
                            onTasksClick = { backStack.add(TasksKey) },
                            onGoalsClick = { backStack.add(GoalsKey) }
                        )
                    }
                    TasksKey -> NavEntry(key) { _ ->
                        TasksRoute(
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        )
                    }
                    GoalsKey -> NavEntry(key) { _ ->
                        GoalsRoute(
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        )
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
                            noteId = key.noteId,
                            highlight = key.highlight,
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
                            onSimilarNoteClick = { similarNoteId ->
                                backStack.add(NoteDetailKey(noteId = similarNoteId))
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
                    is SearchKey -> NavEntry(key) { _ ->
                        SearchRoute(
                            query = key.query,
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
                            onNoteClick = { noteId ->
                                backStack.add(NoteDetailKey(noteId = noteId))
                            },
                            onTestSearchClick = {
                                backStack.add(TestSearchKey)
                            }
                        )
                    }
                    TestSearchKey -> NavEntry(key) { _ ->
                        TestSearchRoute(
                            onBackClick = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            }
                        )
                    }
                    TalkKey -> NavEntry(key) { _ ->
                        TalkRoute()
                    }
                    else -> error("Unknown key: $key")
                }
            }
        }
    }
}
