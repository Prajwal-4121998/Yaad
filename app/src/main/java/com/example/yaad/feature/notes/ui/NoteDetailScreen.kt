package com.example.yaad.feature.notes.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.components.YaadKindChip
import com.example.yaad.core.designsystem.components.YaadStateMessage
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import java.time.Instant
import java.time.LocalDate
import androidx.compose.runtime.LaunchedEffect
import java.util.Locale

@Composable
fun NoteDetailRoute(
    onBackClick: () -> Unit,
    onSimilarNoteClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    noteId: Long = 0L,
    highlight: String = "",
    viewModel: NoteDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(noteId, highlight) {
        if (noteId > 0L) {
            viewModel.setNoteId(noteId, highlight)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NoteDetailEffect.Close -> onBackClick()
            }
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NoteDetailContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onSimilarNoteClick = onSimilarNoteClick,
        modifier = modifier
    )
}

@Composable
fun NoteDetailContent(
    state: NoteDetailUiState,
    onEvent: (NoteDetailEvent) -> Unit,
    onBackClick: () -> Unit,
    onSimilarNoteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            val title = (state as? NoteDetailUiState.Content)?.note?.title ?: ""
            NoteDetailTopBar(
                title = title,
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state) {
                is NoteDetailUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is NoteDetailUiState.NotFound -> {
                    YaadStateMessage(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(R.string.note_detail_not_found_title),
                        body = stringResource(R.string.note_detail_not_found_body),
                        actionLabel = stringResource(R.string.note_detail_back),
                        onAction = onBackClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is NoteDetailUiState.Content -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                                NoteHeaderSection(note = state.note)
                            }
                            if (state.note.text.isNotBlank()) {
                                item {
                                    NoteTextSection(
                                        text = state.note.text,
                                        highlight = state.highlight
                                    )
                                }
                            }
                            if (state.note.todos.isNotEmpty()) {
                                item {
                                    NoteTodosSection(
                                        todos = state.note.todos,
                                        highlight = state.highlight
                                    )
                                }
                            }
                            item {
                                SimilarNotesSection(
                                    similarState = state.similar,
                                    onEvent = onEvent,
                                    onSimilarNoteClick = onSimilarNoteClick
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteDetailTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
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
                    contentDescription = stringResource(R.string.note_detail_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(Dimens.iconSizeMd)
                )
            }
            if (title.isNotBlank()) {
                Text(
                    text = title,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteHeaderSection(
    note: Note,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.lg),
        verticalArrangement = Arrangement.spacedBy(Dimens.sm)
    ) {
        YaadKindChip(
            label = stringResource(note.kind.toLabelRes()),
            icon = note.kind.toIcon(),
            containerColor = note.kind.containerColor(),
            contentColor = note.kind.contentColor()
        )
        note.date?.let { date ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = Dimens.xs)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconSizeXs)
                )
                Text(
                    text = date.toFormattedMediumString(),
                    style = MaterialTheme.typography.bodyMedium.merge(
                        TextStyle(fontFeatureSettings = "tnum")
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        note.amount?.let { amount ->
            Text(
                text = formatAmount(amount),
                style = MaterialTheme.typography.titleMedium.merge(
                    TextStyle(fontFeatureSettings = "tnum")
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Dimens.xs)
            )
        }
    }
}

@Composable
private fun NoteTextSection(
    text: String,
    modifier: Modifier = Modifier,
    highlight: String = ""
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
        Box(modifier = Modifier.padding(Dimens.lg)) {
            val startIndex = if (highlight.isNotBlank()) text.indexOf(highlight, ignoreCase = true) else -1
            if (startIndex != -1) {
                val annotatedString = buildAnnotatedString {
                    append(text.substring(0, startIndex))
                    withStyle(
                        style = SpanStyle(
                            background = MaterialTheme.colorScheme.tertiaryContainer,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        append(text.substring(startIndex, startIndex + highlight.length))
                    }
                    append(text.substring(startIndex + highlight.length))
                }
                Text(
                    text = annotatedString,
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun NoteTodosSection(
    todos: List<String>,
    modifier: Modifier = Modifier,
    highlight: String = ""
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
                text = stringResource(R.string.note_detail_todos_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                todos.forEach { todo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 24.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(Dimens.iconSizeTiny)
                                .padding(top = 2.dp)
                        )
                        val startIndex = if (highlight.isNotBlank()) todo.indexOf(highlight, ignoreCase = true) else -1
                        if (startIndex != -1) {
                            val annotatedString = buildAnnotatedString {
                                append(todo.substring(0, startIndex))
                                withStyle(
                                    style = SpanStyle(
                                        background = MaterialTheme.colorScheme.tertiaryContainer,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                ) {
                                    append(todo.substring(startIndex, startIndex + highlight.length))
                                }
                                append(todo.substring(startIndex + highlight.length))
                            }
                            Text(
                                text = annotatedString,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                text = todo,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarNotesSection(
    similarState: SimilarUiState,
    onEvent: (NoteDetailEvent) -> Unit,
    onSimilarNoteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        Text(
            text = stringResource(R.string.note_detail_similar_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        when (similarState) {
            is SimilarUiState.Loading -> {
                LoadingCard()
            }
            is SimilarUiState.Empty -> {
                EmptyCard()
            }
            is SimilarUiState.Ready -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    similarState.items.forEach { item ->
                        SimilarCard(
                            item = item,
                            onClick = { onSimilarNoteClick(item.noteId) }
                        )
                    }
                }
            }
            is SimilarUiState.ModelMissing -> {
                ModelMissingCard(
                    folderPath = similarState.folderPath,
                    fileName = similarState.fileName
                )
            }
            is SimilarUiState.Failed -> {
                ErrorCard(
                    onRetry = { onEvent(NoteDetailEvent.Retry) }
                )
            }
        }
    }
}

@Composable
private fun SimilarCard(
    item: SimilarItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.similarCardMinHeight)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(Dimens.md))
            ScoreBadge(score = item.score)
        }
    }
}

@Composable
private fun ScoreBadge(
    score: Float,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor, labelRes) = when {
        score >= 0.80f -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            R.string.meaning_lab_score_high
        )
        score >= 0.70f -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            R.string.meaning_lab_score_good
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            R.string.meaning_lab_score_fair
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = Dimens.badgeHorizontalPadding,
                vertical = Dimens.badgeVerticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formatScore(score),
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(fontFeatureSettings = "tnum")
                )
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun LoadingCard(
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
        Row(
            modifier = Modifier
                .padding(horizontal = Dimens.lg, vertical = Dimens.md)
                .defaultMinSize(minHeight = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.meaning_lab_loading_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyCard(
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
        Row(
            modifier = Modifier
                .padding(Dimens.lg)
                .defaultMinSize(minHeight = Dimens.similarCardMinHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconSizeSm)
            )
            Text(
                text = stringResource(R.string.meaning_lab_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ModelMissingCard(
    folderPath: String,
    fileName: String,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val adbCommand = stringResource(R.string.meaning_lab_adb_command, fileName, folderPath)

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
                text = stringResource(R.string.meaning_lab_model_missing_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.meaning_lab_model_missing_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(start = Dimens.md, end = Dimens.xs, top = Dimens.sm, bottom = Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = adbCommand,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(adbCommand))
                        },
                        modifier = Modifier.size(Dimens.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.meaning_lab_copy_adb),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorCard(
    onRetry: () -> Unit,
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
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier
                        .size(Dimens.iconSizeSm)
                        .padding(top = 2.dp)
                )
                Text(
                    text = stringResource(R.string.meaning_lab_error_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(
                onClick = onRetry,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = Dimens.xl, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.meaning_lab_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun formatAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        String.format(Locale.getDefault(), "₹%,d", amount.toLong())
    } else {
        String.format(Locale.getDefault(), "₹%,.2f", amount)
    }
}

private fun formatScore(score: Float): String {
    return String.format(Locale.getDefault(), "%.2f", score)
}

@Preview(name = "Note Detail Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun NoteDetailContentPreviewLight() {
    val sampleNote = Note(
        id = 1,
        kind = NoteKind.BILL,
        title = "BESCOM bill",
        text = "BESCOM Electricity Bill for Account 4920184712. Billing cycle 15 Nov – 15 Dec, 184 kWh consumed. Due date is 22 Dec; pay via UPI before evening to avoid late fee.",
        date = LocalDate.of(2024, 12, 18),
        amount = 1480.0,
        todos = listOf(
            "Check meter reading",
            "Pay ₹1,480 before 22 Dec",
            "Save receipt for landlord"
        ),
        photoPath = null,
        createdAt = Instant.now()
    )
    val sampleSimilar = SimilarUiState.Ready(
        listOf(
            SimilarItem(2, "Water bill — Nov", 0.84f),
            SimilarItem(3, "Internet renewal", 0.72f),
            SimilarItem(4, "Gas cylinder receipt", 0.58f)
        )
    )
    YaadTheme(darkTheme = false) {
        NoteDetailContent(
            state = NoteDetailUiState.Content(sampleNote, sampleSimilar),
            onEvent = {},
            onBackClick = {},
            onSimilarNoteClick = {}
        )
    }
}

@Preview(name = "Note Detail Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NoteDetailContentPreviewDark() {
    val sampleNote = Note(
        id = 1,
        kind = NoteKind.BILL,
        title = "BESCOM bill",
        text = "BESCOM Electricity Bill for Account 4920184712. Billing cycle 15 Nov – 15 Dec, 184 kWh consumed. Due date is 22 Dec; pay via UPI before evening to avoid late fee.",
        date = LocalDate.of(2024, 12, 18),
        amount = 1480.0,
        todos = listOf(
            "Check meter reading",
            "Pay ₹1,480 before 22 Dec",
            "Save receipt for landlord"
        ),
        photoPath = null,
        createdAt = Instant.now()
    )
    val sampleSimilar = SimilarUiState.Ready(
        listOf(
            SimilarItem(2, "Water bill — Nov", 0.84f),
            SimilarItem(3, "Internet renewal", 0.72f),
            SimilarItem(4, "Gas cylinder receipt", 0.58f)
        )
    )
    YaadTheme(darkTheme = true) {
        NoteDetailContent(
            state = NoteDetailUiState.Content(sampleNote, sampleSimilar),
            onEvent = {},
            onBackClick = {},
            onSimilarNoteClick = {}
        )
    }
}

@Preview(name = "Note Detail Loading Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun NoteDetailLoadingPreviewLight() {
    YaadTheme(darkTheme = false) {
        NoteDetailContent(
            state = NoteDetailUiState.Loading,
            onEvent = {},
            onBackClick = {},
            onSimilarNoteClick = {}
        )
    }
}

@Preview(name = "Note Detail Loading Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NoteDetailLoadingPreviewDark() {
    YaadTheme(darkTheme = true) {
        NoteDetailContent(
            state = NoteDetailUiState.Loading,
            onEvent = {},
            onBackClick = {},
            onSimilarNoteClick = {}
        )
    }
}
