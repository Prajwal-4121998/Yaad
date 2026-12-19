package com.example.yaad.feature.agent.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Warning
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import java.time.LocalDate

@Composable
fun TasksRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TasksContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun TasksContent(
    state: TasksUiState,
    onEvent: (TasksEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TasksTopBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.pageMargin)
            ) {
                when (state) {
                    is TasksUiState.Loading -> {
                        TasksLoadingState(
                            modifier = Modifier.widthIn(max = Dimens.contentMaxWidth)
                        )
                    }
                    is TasksUiState.Empty -> {
                        TasksEmptyState(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = Dimens.contentMaxWidth)
                        )
                    }
                    is TasksUiState.Content -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = Dimens.contentMaxWidth),
                            contentPadding = PaddingValues(
                                top = Dimens.xs,
                                bottom = Dimens.xl
                            ),
                            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                        ) {
                            items(
                                items = state.items,
                                key = { item -> item.id }
                            ) { item ->
                                TaskRowItem(
                                    item = item,
                                    onToggle = { done -> onEvent(TasksEvent.Toggle(item.id, done)) }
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
private fun TasksTopBar(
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
                        contentDescription = stringResource(R.string.tasks_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
                Text(
                    text = stringResource(R.string.tasks_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TasksLoadingState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Dimens.xs),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        Surface(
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
                    text = stringResource(R.string.tasks_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            repeat(3) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = Dimens.borderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                ) {}
            }
        }
    }
}

@Composable
private fun TasksEmptyState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = Dimens.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Checklist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Box(modifier = Modifier.padding(top = Dimens.md)) {
            Text(
                text = stringResource(R.string.tasks_empty_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = Dimens.emptyTextMaxWidth)
            )
        }
    }
}

@Composable
private fun TaskRowItem(
    item: TaskUiItem,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        item.isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        item.done -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }

    val backgroundColor = when {
        item.done -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val checkboxDescription = if (item.done) {
        stringResource(R.string.tasks_mark_not_done, item.title)
    } else {
        stringResource(R.string.tasks_mark_done, item.title)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp),
        shape = MaterialTheme.shapes.medium,
        color = backgroundColor,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.minTouchTarget)
                    .selectable(
                        selected = item.done,
                        onClick = { onToggle(!item.done) },
                        role = Role.Checkbox
                    )
                    .semantics {
                        role = Role.Checkbox
                        contentDescription = checkboxDescription
                    },
                contentAlignment = Alignment.Center
            ) {
                if (item.done) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(2.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.size(20.dp),
                        shape = RoundedCornerShape(2.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    ) {}
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = Dimens.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.isOverdue && item.due != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.due.toFormattedTaskDateString(),
                            style = MaterialTheme.typography.bodyMedium.merge(
                                TextStyle(fontFeatureSettings = "tnum")
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = stringResource(R.string.tasks_overdue),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (item.due != null) {
                    Text(
                        text = item.due.toFormattedTaskDateString(),
                        style = MaterialTheme.typography.bodyMedium.merge(
                            TextStyle(fontFeatureSettings = "tnum")
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
            }
        }
    }
}

// Previews
@Preview(name = "Tasks Loading Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TasksLoadingPreviewLight() {
    YaadTheme(darkTheme = false) {
        TasksContent(
            state = TasksUiState.Loading,
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Tasks Empty Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TasksEmptyPreviewLight() {
    YaadTheme(darkTheme = false) {
        TasksContent(
            state = TasksUiState.Empty,
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Tasks Content Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun TasksContentPreviewLight() {
    val sampleItems = listOf(
        TaskUiItem(
            id = 1,
            title = "Pay BESCOM electricity bill",
            due = LocalDate.now().minusDays(2),
            done = false,
            isOverdue = true
        ),
        TaskUiItem(
            id = 2,
            title = "Pay the rent",
            due = LocalDate.now().plusDays(2),
            done = false,
            isOverdue = false
        ),
        TaskUiItem(
            id = 3,
            title = "Call the plumber",
            due = LocalDate.now().plusDays(4),
            done = false,
            isOverdue = false
        ),
        TaskUiItem(
            id = 4,
            title = "Buy groceries",
            due = LocalDate.now().minusDays(1),
            done = true,
            isOverdue = false
        )
    )
    YaadTheme(darkTheme = false) {
        TasksContent(
            state = TasksUiState.Content(sampleItems),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Tasks Content Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TasksContentPreviewDark() {
    val sampleItems = listOf(
        TaskUiItem(
            id = 1,
            title = "Pay BESCOM electricity bill",
            due = LocalDate.now().minusDays(2),
            done = false,
            isOverdue = true
        ),
        TaskUiItem(
            id = 2,
            title = "Pay the rent",
            due = LocalDate.now().plusDays(2),
            done = false,
            isOverdue = false
        ),
        TaskUiItem(
            id = 3,
            title = "Call the plumber",
            due = LocalDate.now().plusDays(4),
            done = false,
            isOverdue = false
        )
    )
    YaadTheme(darkTheme = true) {
        TasksContent(
            state = TasksUiState.Content(sampleItems),
            onEvent = {},
            onBackClick = {}
        )
    }
}
