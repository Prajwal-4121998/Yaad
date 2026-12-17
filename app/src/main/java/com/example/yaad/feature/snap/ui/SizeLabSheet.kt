package com.example.yaad.feature.snap.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.components.YaadStateMessage
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.snap.domain.SizeResult
import com.example.yaad.feature.snap.domain.baseline
import com.example.yaad.feature.snap.domain.matches
import java.util.Locale

@Composable
fun SizeLabSheetRoute(
    photoUri: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SizeLabViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(photoUri) {
        if (photoUri.isNotBlank()) {
            viewModel.onEvent(SizeLabEvent.RunClicked(photoUri))
        }
    }

    SizeLabSheetContent(
        state = uiState,
        onRun = { viewModel.onEvent(SizeLabEvent.RunClicked(photoUri)) },
        onDismiss = {
            viewModel.onEvent(SizeLabEvent.CancelClicked)
            onDismiss()
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizeLabSheetContent(
    state: SizeLabUiState,
    onRun: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.pageMargin)
                .padding(bottom = Dimens.xl),
            verticalArrangement = Arrangement.spacedBy(Dimens.lg)
        ) {
            Text(
                text = stringResource(R.string.lab_size_lab_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(R.string.lab_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val isRunning = state is SizeLabUiState.Running
            Button(
                onClick = onRun,
                enabled = !isRunning,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Dimens.iconSizeXs),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    }
                    Text(
                        text = stringResource(R.string.lab_run_comparison),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            when (state) {
                is SizeLabUiState.Idle -> {}
                is SizeLabUiState.Running -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Dimens.section),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.lab_running),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is SizeLabUiState.Done -> {
                    val results = state.results.sortedBy { it.maxSide }
                    val baseline = results.baseline()
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(Dimens.md),
                        contentPadding = PaddingValues(bottom = Dimens.xl)
                    ) {
                        items(results) { result ->
                            SizeResultCard(
                                result = result,
                                baseline = baseline
                            )
                        }
                    }
                }
                is SizeLabUiState.Error -> {
                    YaadStateMessage(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(R.string.lab_comparison_failed),
                        body = "",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SizeResultCard(
    result: SizeResult,
    baseline: SizeResult?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            val tokensText = if (result.imageTokens != null) {
                String.format(Locale.US, "%,d tokens", result.imageTokens)
            } else {
                "n/a"
            }
            val seconds = result.ms / 1000.0
            val formattedHeader = stringResource(R.string.lab_header_format, result.maxSide, result.kb, tokensText, seconds)

            Text(
                text = formattedHeader,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (result.failed) {
                Text(
                    text = stringResource(R.string.lab_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                val readableStr = if (result.readable) {
                    stringResource(R.string.lab_yes)
                } else {
                    stringResource(R.string.lab_no)
                }
                Text(
                    text = stringResource(R.string.lab_readable, readableStr),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.lab_title_label, result.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val dateStr = if (!result.date.isNullOrBlank()) {
                    stringResource(R.string.lab_date_label, result.date)
                } else {
                    stringResource(R.string.lab_date_none)
                }
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val amountStr = if (result.amount != null) {
                    stringResource(R.string.lab_amount_label, result.amount)
                } else {
                    stringResource(R.string.lab_amount_none)
                }
                Text(
                    text = amountStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 120.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = result.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (baseline != null) {
                    val isBaseline = (result == baseline)
                    val matchesBaseline = result.matches(baseline)
                    val tagText = if (isBaseline) {
                        stringResource(R.string.lab_baseline_tag)
                    } else if (matchesBaseline) {
                        stringResource(R.string.lab_same_as_largest)
                    } else {
                        stringResource(R.string.lab_differs_from_largest)
                    }
                    val tagIcon = if (isBaseline || matchesBaseline) {
                        Icons.Outlined.Check
                    } else {
                        Icons.Outlined.Warning
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(top = Dimens.xs)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.sm, vertical = Dimens.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                        ) {
                            Icon(
                                imageVector = tagIcon,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconSizeXs),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tagText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SizeLabSheetContentIdlePreview() {
    YaadTheme {
        SizeLabSheetContent(
            state = SizeLabUiState.Idle,
            onRun = {},
            onDismiss = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabSheetContentRunningPreview() {
    YaadTheme {
        SizeLabSheetContent(
            state = SizeLabUiState.Running,
            onRun = {},
            onDismiss = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabSheetContentDonePreview() {
    YaadTheme {
        SizeLabSheetContent(
            state = SizeLabUiState.Done(
                listOf(
                    SizeResult(
                        maxSide = 384,
                        kb = 12,
                        imageTokens = 85,
                        ms = 620,
                        readable = true,
                        title = "Grocery bill",
                        text = "Milk, Eggs, Bread",
                        date = "2025-01-15",
                        amount = 45.50,
                        failed = false
                    ),
                    SizeResult(
                        maxSide = 1024,
                        kb = 48,
                        imageTokens = 340,
                        ms = 1450,
                        readable = true,
                        title = "Grocery bill",
                        text = "Milk, Eggs, Bread, Butter, Cheese",
                        date = "2025-01-15",
                        amount = 45.50,
                        failed = false
                    ),
                    SizeResult(
                        maxSide = 2048,
                        kb = 180,
                        imageTokens = null,
                        ms = 0,
                        readable = false,
                        title = "",
                        text = "",
                        date = null,
                        amount = null,
                        failed = true
                    )
                )
            ),
            onRun = {},
            onDismiss = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabSheetContentErrorPreview() {
    YaadTheme {
        SizeLabSheetContent(
            state = SizeLabUiState.Error,
            onRun = {},
            onDismiss = {}
        )
    }
}
