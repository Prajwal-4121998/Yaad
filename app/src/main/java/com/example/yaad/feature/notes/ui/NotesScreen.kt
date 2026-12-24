package com.example.yaad.feature.notes.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.yaad.R
import com.example.yaad.core.designsystem.components.EmptyIllustration
import com.example.yaad.core.designsystem.components.YaadKindChip
import com.example.yaad.core.designsystem.components.YaadStateMessage
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import java.io.File
import java.time.Instant
import java.time.LocalDate

@Composable
fun NotesRoute(
    onSnapClick: () -> Unit,
    onNoteClick: (Long) -> Unit = {},
    onMeaningLabClick: () -> Unit = {},
    onTestSearchClick: () -> Unit = {},
    onOpenExam: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NotesContent(
        state = uiState,
        onSnapClick = onSnapClick,
        onNoteClick = onNoteClick,
        onMeaningLabClick = onMeaningLabClick,
        onTestSearchClick = onTestSearchClick,
        onOpenExam = onOpenExam,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesContent(
    state: NotesUiState,
    onSnapClick: () -> Unit,
    onNoteClick: (Long) -> Unit = {},
    onMeaningLabClick: () -> Unit = {},
    onTestSearchClick: () -> Unit = {},
    onOpenExam: () -> Unit = {},
    initialMenuExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var displayState by remember { mutableStateOf(state) }
    var spinnerShownAt by remember { mutableLongStateOf(0L) }
    var menuExpanded by remember { mutableStateOf(initialMenuExpanded) }

    LaunchedEffect(state) {
        if (state is NotesUiState.Loading) {
            spinnerShownAt = 0L
            displayState = NotesUiState.Loading
            delay(300)
            spinnerShownAt = System.currentTimeMillis()
        } else {
            if (spinnerShownAt > 0L) {
                val elapsed = System.currentTimeMillis() - spinnerShownAt
                val remaining = 400L - elapsed
                if (remaining > 0L) {
                    delay(remaining)
                }
            }
            displayState = state
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = Dimens.pageMargin,
                        end = Dimens.pageMargin,
                        top = Dimens.xl,
                        bottom = Dimens.lg
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(Dimens.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.notes_more_options),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.notes_labs),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {},
                                enabled = false
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_meaning_lab)) },
                                onClick = {
                                    menuExpanded = false
                                    onMeaningLabClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_test_search)) },
                                onClick = {
                                    menuExpanded = false
                                    onTestSearchClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notes_ask_exam)) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenExam()
                                }
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (displayState is NotesUiState.Content) {
                ExtendedFloatingActionButton(
                    onClick = onSnapClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.snap_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val currentState = displayState) {
                is NotesUiState.Loading -> {
                    if (spinnerShownAt > 0L) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Dimens.md)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.notes_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
                is NotesUiState.Empty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = Dimens.pageMargin),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Dimens.xl, Alignment.CenterVertically)
                        ) {
                            EmptyIllustration(
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Text(
                                text = stringResource(R.string.notes_empty_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .widthIn(max = Dimens.emptyTextMaxWidth)
                            )
                            Button(
                                onClick = onSnapClick,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
                            ) {
                                Text(
                                    text = stringResource(R.string.snap_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                is NotesUiState.Content -> {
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
                                bottom = Dimens.listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            items(
                                items = currentState.notes,
                                key = { note -> note.id }
                            ) { note ->
                                NoteCard(
                                    note = note,
                                    onClick = { onNoteClick(note.id) }
                                )
                            }
                        }
                    }
                }
                is NotesUiState.Error -> {
                    YaadStateMessage(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(R.string.notes_error_title),
                        body = stringResource(R.string.notes_error_body),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.cardMinHeight)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(Dimens.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.lg)
        ) {
            NoteImage(
                photoPath = note.photoPath,
                title = note.title
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (note.date != null) 6.dp else Dimens.sm)
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                note.date?.let { date ->
                    Text(
                        text = date.toFormattedMediumString(),
                        style = MaterialTheme.typography.bodyMedium.merge(
                            TextStyle(fontFeatureSettings = "tnum")
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                YaadKindChip(
                    label = stringResource(note.kind.toLabelRes()),
                    icon = note.kind.toIcon(),
                    containerColor = note.kind.containerColor(),
                    contentColor = note.kind.contentColor()
                )
            }
        }
    }
}

@Composable
private fun NoteImage(
    photoPath: String?,
    title: String,
    modifier: Modifier = Modifier
) {
    val imageShape = MaterialTheme.shapes.small
    val photoDescription = stringResource(R.string.note_photo_description, title)
    if (!photoPath.isNullOrBlank()) {
        AsyncImage(
            model = File(photoPath),
            contentDescription = photoDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(Dimens.cardImageSize)
                .clip(imageShape)
        )
    } else {
        Box(
            modifier = modifier
                .size(Dimens.cardImageSize)
                .clip(imageShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = photoDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val sampleNotesForPreview = listOf(
    Note(
        id = 1,
        kind = NoteKind.BILL,
        title = "BESCOM bill",
        text = "Electric bill for December",
        date = LocalDate.of(2024, 12, 18),
        amount = 1250.0,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    ),
    Note(
        id = 2,
        kind = NoteKind.INVITE,
        title = "Rahul's wedding",
        text = "Wedding ceremony at 6 PM",
        date = LocalDate.of(2025, 1, 24),
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )
)

@Preview(name = "Notes Menu Closed Light", device = "spec:width=390dp,height=915dp")
@Composable
private fun NotesMenuClosedLightPreview() {
    YaadTheme(darkTheme = false) {
        NotesContent(
            state = NotesUiState.Content(sampleNotesForPreview),
            onSnapClick = {}
        )
    }
}

@Preview(name = "Notes Menu Closed Dark", device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotesMenuClosedDarkPreview() {
    YaadTheme(darkTheme = true) {
        NotesContent(
            state = NotesUiState.Content(sampleNotesForPreview),
            onSnapClick = {}
        )
    }
}

@Preview(name = "Notes Menu Open Light", device = "spec:width=390dp,height=915dp")
@Composable
private fun NotesMenuOpenLightPreview() {
    YaadTheme(darkTheme = false) {
        NotesContent(
            state = NotesUiState.Content(sampleNotesForPreview),
            onSnapClick = {},
            initialMenuExpanded = true
        )
    }
}

@Preview(name = "Notes Menu Open Dark", device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotesMenuOpenDarkPreview() {
    YaadTheme(darkTheme = true) {
        NotesContent(
            state = NotesUiState.Content(sampleNotesForPreview),
            onSnapClick = {},
            initialMenuExpanded = true
        )
    }
}
