package com.example.yaad.feature.ask.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.ask.domain.AskCitation
import com.example.yaad.feature.ask.domain.AskSource
import com.example.yaad.feature.ask.domain.AskStage
import com.example.yaad.feature.ask.domain.Reason
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.notes.ui.toFormattedMediumString
import java.time.Instant
import java.time.LocalDate

@Composable
fun AskRoute(
    onBackClick: () -> Unit,
    onNoteClick: (Long, String) -> Unit,
    onSearchClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AskViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AskEffect.OpenNote -> onNoteClick(effect.noteId, effect.quote)
                is AskEffect.OpenSearch -> onSearchClick(effect.query)
            }
        }
    }

    AskContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun AskContent(
    state: AskUiState,
    onEvent: (AskEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWorking = state.turns.any { it.status is AskTurn.Status.Working }

    Scaffold(
        modifier = modifier,
        topBar = {
            AskTopBar()
        },
        bottomBar = {
            AskBottomInput(
                draft = state.draft,
                isWorking = isWorking,
                onEvent = onEvent
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.turns.isEmpty()) {
                AskEmptyState(
                    onExampleChosen = { onEvent(AskEvent.ExampleChosen(it)) }
                )
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(state.turns.size, state.turns.lastOrNull()?.status) {
                    if (state.turns.isNotEmpty()) {
                        listState.animateScrollToItem(state.turns.lastIndex)
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = Dimens.contentMaxWidth),
                        contentPadding = PaddingValues(
                            start = Dimens.pageMargin,
                            end = Dimens.pageMargin,
                            top = Dimens.md,
                            bottom = Dimens.xl
                        ),
                        verticalArrangement = Arrangement.spacedBy(Dimens.lg)
                    ) {
                        items(
                            items = state.turns,
                            key = { turn -> turn.id }
                        ) { turn ->
                            AskTurnItem(
                                turn = turn,
                                onEvent = onEvent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AskTopBar(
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
                Text(
                    text = stringResource(R.string.ask_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AskEmptyState(
    onExampleChosen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val example1 = stringResource(R.string.ask_example_1)
    val example2 = stringResource(R.string.ask_example_2)
    val example3 = stringResource(R.string.ask_example_3)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.pageMargin),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = Dimens.contentMaxWidth),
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    Text(
                        text = stringResource(R.string.ask_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ask_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    ExampleChipButton(
                        text = example1,
                        onClick = { onExampleChosen(example1) }
                    )
                    ExampleChipButton(
                        text = example2,
                        onClick = { onExampleChosen(example2) }
                    )
                    ExampleChipButton(
                        text = example3,
                        onClick = { onExampleChosen(example3) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExampleChipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        contentPadding = PaddingValues(horizontal = Dimens.lg, vertical = Dimens.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSizeXs)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun AskTurnItem(
    turn: AskTurn,
    onEvent: (AskEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        UserQuestionBubble(question = turn.question)

        when (val status = turn.status) {
            is AskTurn.Status.Working -> {
                AskWorkingCard(stage = status.stage)
            }
            is AskTurn.Status.Grounded -> {
                AskGroundedCard(
                    status = status,
                    turnId = turn.id,
                    onEvent = onEvent
                )
            }
            is AskTurn.Status.NotInNotes -> {
                AskNotInNotesCard(
                    status = status,
                    turnId = turn.id,
                    onEvent = onEvent
                )
            }
            is AskTurn.Status.Failed -> {
                AskFailedCard(
                    turnId = turn.id,
                    onEvent = onEvent
                )
            }
        }
    }
}

@Composable
private fun UserQuestionBubble(
    question: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.85f),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(
                modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md)
            ) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
private fun AskWorkingCard(
    stage: AskStage,
    modifier: Modifier = Modifier
) {
    val text = when (stage) {
        is AskStage.Searching -> stringResource(R.string.ask_searching)
        is AskStage.Reading -> pluralStringResource(R.plurals.ask_reading_plurals, stage.count, stage.count)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.merge(
                    TextStyle(fontFeatureSettings = "tnum")
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AskGroundedCard(
    status: AskTurn.Status.Grounded,
    turnId: String,
    onEvent: (AskEvent) -> Unit,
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
            Text(
                text = status.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (status.citations.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = Dimens.sm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ask_from_your_notes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    status.citations.forEachIndexed { index, citation ->
                        CitationCard(
                            citation = citation,
                            onClick = { onEvent(AskEvent.OpenSource(turnId, index)) }
                        )
                    }
                }
            }

            if (status.sentCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.ask_sent_count, status.sentCount, status.sentCount),
                    style = MaterialTheme.typography.labelSmall.merge(
                        TextStyle(fontFeatureSettings = "tnum")
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CitationCard(
    citation: AskCitation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val note = citation.source.note
    val dateString = note.date?.toFormattedMediumString() ?: ""
    val talkBackLabel = stringResource(R.string.ask_citation_description, note.title)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.similarCardMinHeight)
            .semantics(mergeDescendants = true) {
                contentDescription = talkBackLabel
            },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (dateString.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(Dimens.md))
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelMedium.merge(
                            TextStyle(fontFeatureSettings = "tnum")
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "“${citation.quote}”",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AskNotInNotesCard(
    status: AskTurn.Status.NotInNotes,
    turnId: String,
    onEvent: (AskEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.md),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(Dimens.iconSizeSm)
                        .padding(top = 2.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    Text(
                        text = stringResource(R.string.ask_not_in_notes_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(status.reason.toMessageRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = { onEvent(AskEvent.SearchInstead(turnId)) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = PaddingValues(horizontal = Dimens.xl, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeXs)
                    )
                    Text(
                        text = stringResource(R.string.ask_search_instead),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AskFailedCard(
    turnId: String,
    onEvent: (AskEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.md),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.WifiOff,
                    contentDescription = null,
                    modifier = Modifier
                        .size(Dimens.iconSizeSm)
                        .padding(top = 2.dp)
                )
                Text(
                    text = stringResource(R.string.ask_error_network),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(
                onClick = { onEvent(AskEvent.Retry(turnId)) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = Dimens.xl, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.ask_try_again),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AskBottomInput(
    draft: String,
    isWorking: Boolean,
    onEvent: (AskEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = Dimens.pageMargin, vertical = Dimens.md)
                .defaultMinSize(minHeight = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = Dimens.minTouchTarget),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.lg),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.ask_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { onEvent(AskEvent.DraftChanged(it)) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (draft.isNotBlank() && !isWorking) {
                                    keyboardController?.hide()
                                    onEvent(AskEvent.Send)
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    keyboardController?.hide()
                    onEvent(AskEvent.Send)
                },
                enabled = draft.isNotBlank() && !isWorking,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeTiny)
                    )
                    Text(
                        text = stringResource(R.string.ask_send),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

// Previews
@Preview(name = "Ask Empty Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskEmptyPreviewLight() {
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Empty Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AskEmptyPreviewDark() {
    YaadTheme(darkTheme = true) {
        AskContent(
            state = AskUiState(),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Working Searching Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskWorkingSearchingPreviewLight() {
    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my electricity bill due?",
            status = AskTurn.Status.Working(AskStage.Searching)
        )
    )
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Working Reading Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskWorkingReadingPreviewLight() {
    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my electricity bill due?",
            status = AskTurn.Status.Working(AskStage.Reading(4))
        )
    )
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Grounded Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskGroundedPreviewLight() {
    val sampleNote1 = Note(
        id = 1,
        kind = NoteKind.BILL,
        title = "BESCOM bill",
        text = "Electric bill",
        date = LocalDate.of(2024, 12, 18),
        amount = 1480.0,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )
    val sampleNote2 = Note(
        id = 2,
        kind = NoteKind.BILL,
        title = "Water bill — Nov",
        text = "Water bill",
        date = LocalDate.of(2024, 11, 29),
        amount = 420.0,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my electricity bill due and how much is it?",
            status = AskTurn.Status.Grounded(
                text = "Your BESCOM electricity bill of ₹1,480 is due on 22 Dec. You can pay it via UPI before evening to avoid a late fee.",
                citations = listOf(
                    AskCitation(
                        source = AskSource(1, sampleNote1, "Due date is 22 Dec; pay ₹1,480 via UPI before evening to avoid late fee."),
                        quote = "Due date is 22 Dec; pay ₹1,480 via UPI before evening to avoid late fee."
                    ),
                    AskCitation(
                        source = AskSource(2, sampleNote2, "BWSSB monthly water charges ₹420 for meter reading 1108."),
                        quote = "BWSSB monthly water charges ₹420 for meter reading 1108."
                    )
                ),
                sentCount = 4
            )
        )
    )
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Grounded Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AskGroundedPreviewDark() {
    val sampleNote1 = Note(
        id = 1,
        kind = NoteKind.BILL,
        title = "BESCOM bill",
        text = "Electric bill",
        date = LocalDate.of(2024, 12, 18),
        amount = 1480.0,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my electricity bill due?",
            status = AskTurn.Status.Grounded(
                text = "Your BESCOM electricity bill of ₹1,480 is due on 22 Dec.",
                citations = listOf(
                    AskCitation(
                        source = AskSource(1, sampleNote1, "Due date is 22 Dec; pay ₹1,480 via UPI."),
                        quote = "Due date is 22 Dec; pay ₹1,480 via UPI."
                    )
                ),
                sentCount = 4
            )
        )
    )
    YaadTheme(darkTheme = true) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Not Found Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskNotFoundPreviewLight() {
    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my dentist appointment?",
            status = AskTurn.Status.NotInNotes(
                reason = Reason.NoCloseNote,
                sentCount = 0
            )
        )
    )
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Ask Network Error Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AskNetworkErrorPreviewLight() {
    val sampleTurns = listOf(
        AskTurn(
            id = "1",
            question = "When is my electricity bill due?",
            status = AskTurn.Status.Failed(retryable = true)
        )
    )
    YaadTheme(darkTheme = false) {
        AskContent(
            state = AskUiState(turns = sampleTurns),
            onEvent = {},
            onBackClick = {}
        )
    }
}
