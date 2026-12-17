package com.example.yaad.feature.search.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.search.domain.EvaluationFailure
import com.example.yaad.feature.search.domain.EvaluationResult
import com.example.yaad.feature.search.domain.Probe
import com.example.yaad.feature.search.domain.SearchMode

@Composable
fun TestSearchRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TestSearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TestSearchContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun TestSearchContent(
    state: TestSearchUiState,
    onEvent: (TestSearchEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TestSearchTopBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimens.contentMaxWidth),
                contentPadding = PaddingValues(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.sm,
                    bottom = Dimens.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.xl)
            ) {
                item {
                    IndexConfigSection(
                        indexStats = state.indexStats,
                        isIndexing = state.isIndexing,
                        selectedChunkSize = state.selectedChunkSize,
                        onEvent = onEvent
                    )
                }

                item {
                    TestQuestionsSection(
                        probes = state.probes,
                        skippedCount = state.skippedCount,
                        notes = state.notes,
                        currentQuestion = state.currentQuestion,
                        selectedNoteId = state.selectedNoteId,
                        isIndexing = state.isIndexing,
                        runState = state.runState,
                        onEvent = onEvent
                    )
                }

                when (val rs = state.runState) {
                    is TestRunState.Running -> {
                        item {
                            RunningStatusSection(totalProbes = state.probes.size)
                        }
                    }
                    is TestRunState.Done -> {
                        item {
                            ResultsTableSection(results = rs.results)
                        }
                        val allFailures = rs.results.values.flatMap { it.failures }.distinctBy { it.question }
                        if (allFailures.isNotEmpty()) {
                            item {
                                FailedQuestionsSection(
                                    failures = allFailures,
                                    notes = state.notes
                                )
                            }
                        }
                    }
                    is TestRunState.NotRun -> {
                        // Not run state
                    }
                }
            }
        }
    }
}

@Composable
private fun TestSearchTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .defaultMinSize(minHeight = Dimens.topBarMinHeight)
                .padding(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.md,
                    bottom = Dimens.sm
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.test_search_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
                Text(
                    text = stringResource(R.string.test_search_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun IndexConfigSection(
    indexStats: IndexStats,
    isIndexing: Boolean,
    selectedChunkSize: Int,
    onEvent: (TestSearchEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconSizeXs)
                )
                Text(
                    text = stringResource(R.string.test_search_index_stats, indexStats.notesCount, indexStats.chunksCount),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isIndexing) {
                    Spacer(modifier = Modifier.width(Dimens.xs))
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.test_search_indexing),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Text(
                    text = stringResource(R.string.test_search_chunk_size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(200, 600, 1500).forEach { size ->
                        val isSelected = selectedChunkSize == size
                        FilterChip(
                            selected = isSelected,
                            onClick = { onEvent(TestSearchEvent.ChunkSizeSelected(size)) },
                            label = {
                                Text(
                                    text = size.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(Dimens.iconSizeXs)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { onEvent(TestSearchEvent.Rebuild) },
                enabled = !isIndexing,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                border = BorderStroke(0.dp, MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Spacer(modifier = Modifier.width(Dimens.sm))
                Text(
                    text = stringResource(R.string.test_search_rebuild_index),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun TestQuestionsSection(
    probes: List<ProbeItem>,
    skippedCount: Int,
    notes: List<NotePickerItem>,
    currentQuestion: String,
    selectedNoteId: Long?,
    isIndexing: Boolean,
    runState: TestRunState,
    onEvent: (TestSearchEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val selectedNoteTitle = notes.find { it.id == selectedNoteId }?.title

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        Text(
            text = stringResource(R.string.test_search_test_questions),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (probes.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                probes.forEach { probeItem ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = probeItem.probe.question,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = probeItem.noteTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEvent(TestSearchEvent.RemoveProbe(probeItem.probe)) },
                                modifier = Modifier.size(Dimens.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.test_search_remove_probe),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (skippedCount > 0) {
            Text(
                text = stringResource(R.string.test_search_skipped_probes, skippedCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Add row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            OutlinedTextField(
                value = currentQuestion,
                onValueChange = { onEvent(TestSearchEvent.QuestionChanged(it)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.test_search_add_question_placeholder),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            Box {
                Button(
                    onClick = { menuExpanded = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                ) {
                    Text(
                        text = selectedNoteTitle ?: stringResource(R.string.test_search_pick_note),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    notes.forEach { note ->
                        DropdownMenuItem(
                            text = { Text(note.title) },
                            onClick = {
                                onEvent(TestSearchEvent.NotePicked(note.id))
                                menuExpanded = false
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = { onEvent(TestSearchEvent.AddProbe) },
                enabled = currentQuestion.isNotBlank() && selectedNoteId != null,
                modifier = Modifier.size(Dimens.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.test_search_add_probe),
                    tint = if (currentQuestion.isNotBlank() && selectedNoteId != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    }
                )
            }
        }

        // Run button
        val isRunning = runState is TestRunState.Running
        Button(
            onClick = { onEvent(TestSearchEvent.Run) },
            enabled = !isIndexing && !isRunning && probes.isNotEmpty(),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = Dimens.minTouchTarget)
        ) {
            Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSizeTiny)
            )
            Spacer(modifier = Modifier.width(Dimens.sm))
            Text(
                text = if (isRunning) stringResource(R.string.test_search_running) else stringResource(R.string.test_search_run),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun RunningStatusSection(
    totalProbes: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.test_search_running_status, totalProbes),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ResultsTableSection(
    results: Map<SearchMode, EvaluationResult>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        Text(
            text = stringResource(R.string.test_search_results_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = Dimens.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header row
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.lg, vertical = Dimens.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.test_search_header_mode),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.test_search_header_recall),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.test_search_header_ms),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                listOf(SearchMode.WORDS, SearchMode.MEANING, SearchMode.BOTH).forEach { mode ->
                    val eval = results[mode]
                    val isBoth = mode == SearchMode.BOTH
                    val rowBg = if (isBoth) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }

                    Surface(
                        color = rowBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Dimens.lg, vertical = Dimens.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (mode) {
                                    SearchMode.WORDS -> stringResource(R.string.search_mode_words)
                                    SearchMode.MEANING -> stringResource(R.string.search_mode_meaning)
                                    SearchMode.BOTH -> stringResource(R.string.search_mode_both)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = eval?.let {
                                    stringResource(R.string.test_search_recall_format, it.foundCount, it.total)
                                } ?: "-",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = eval?.let {
                                    stringResource(R.string.test_search_ms_format, it.averageMillis.toInt())
                                } ?: "-",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FailedQuestionsSection(
    failures: List<EvaluationFailure>,
    notes: List<NotePickerItem>,
    modifier: Modifier = Modifier
) {
    val notesMap = remember(notes) { notes.associateBy { it.id } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(Dimens.iconSizeTiny)
            )
            Text(
                text = stringResource(R.string.test_search_failed_questions),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            failures.forEach { failure ->
                val expectedTitle = notesMap[failure.expectedNoteId]?.title ?: "Note ${failure.expectedNoteId}"
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.md),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(top = 2.dp)
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = failure.question,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = stringResource(R.string.test_search_expected_note, expectedTitle),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

// Previews
@Preview(name = "Test Search Default Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TestSearchDefaultPreviewLight() {
    YaadTheme(darkTheme = false) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                probes = listOf(
                    ProbeItem(probe = Probe("When is the power bill due?", 1L), noteTitle = "BESCOM bill"),
                    ProbeItem(probe = Probe("Where is Rahul's reception?", 2L), noteTitle = "Rahul's wedding")
                )
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Test Search Default Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TestSearchDefaultPreviewDark() {
    YaadTheme(darkTheme = true) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                probes = listOf(
                    ProbeItem(probe = Probe("When is the power bill due?", 1L), noteTitle = "BESCOM bill"),
                    ProbeItem(probe = Probe("Where is Rahul's reception?", 2L), noteTitle = "Rahul's wedding")
                )
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Test Search Running Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TestSearchRunningPreviewLight() {
    YaadTheme(darkTheme = false) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                probes = listOf(
                    ProbeItem(probe = Probe("When is the power bill due?", 1L), noteTitle = "BESCOM bill")
                ),
                runState = TestRunState.Running
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Test Search Running Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TestSearchRunningPreviewDark() {
    YaadTheme(darkTheme = true) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                probes = listOf(
                    ProbeItem(probe = Probe("When is the power bill due?", 1L), noteTitle = "BESCOM bill")
                ),
                runState = TestRunState.Running
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Test Search Done Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TestSearchDonePreviewLight() {
    val results = mapOf(
        SearchMode.WORDS to EvaluationResult(
            mode = SearchMode.WORDS,
            foundCount = 2,
            total = 3,
            recallAt5 = 0.67f,
            averageMillis = 12.0,
            failures = listOf(
                EvaluationFailure("Where can I park after 8pm?", 3L, null)
            )
        ),
        SearchMode.MEANING to EvaluationResult(
            mode = SearchMode.MEANING,
            foundCount = 2,
            total = 3,
            recallAt5 = 0.80f,
            averageMillis = 48.0,
            failures = emptyList()
        ),
        SearchMode.BOTH to EvaluationResult(
            mode = SearchMode.BOTH,
            foundCount = 3,
            total = 3,
            recallAt5 = 1.00f,
            averageMillis = 54.0,
            failures = emptyList()
        )
    )
    YaadTheme(darkTheme = false) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                notes = listOf(
                    NotePickerItem(3L, "Parking sign")
                ),
                runState = TestRunState.Done(results)
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Test Search Done Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TestSearchDonePreviewDark() {
    val results = mapOf(
        SearchMode.WORDS to EvaluationResult(
            mode = SearchMode.WORDS,
            foundCount = 2,
            total = 3,
            recallAt5 = 0.67f,
            averageMillis = 12.0,
            failures = listOf(
                EvaluationFailure("Where can I park after 8pm?", 3L, null)
            )
        ),
        SearchMode.MEANING to EvaluationResult(
            mode = SearchMode.MEANING,
            foundCount = 2,
            total = 3,
            recallAt5 = 0.80f,
            averageMillis = 48.0,
            failures = emptyList()
        ),
        SearchMode.BOTH to EvaluationResult(
            mode = SearchMode.BOTH,
            foundCount = 3,
            total = 3,
            recallAt5 = 1.00f,
            averageMillis = 54.0,
            failures = emptyList()
        )
    )
    YaadTheme(darkTheme = true) {
        TestSearchContent(
            state = TestSearchUiState(
                indexStats = IndexStats(notesCount = 15, chunksCount = 31),
                notes = listOf(
                    NotePickerItem(3L, "Parking sign")
                ),
                runState = TestRunState.Done(results)
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}
