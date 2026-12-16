package com.example.yaad.feature.meaning.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.notes.ui.ErrorCard
import com.example.yaad.feature.notes.ui.ModelMissingCard
import java.util.Locale

@Composable
fun MeaningLabRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeaningLabViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MeaningLabContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun MeaningLabContent(
    state: MeaningLabUiState,
    onEvent: (MeaningLabEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            MeaningLabTopBar(onBackClick = onBackClick)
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
                    top = Dimens.xl,
                    bottom = Dimens.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.xl)
            ) {
                when (val ms = state.modelState) {
                    is MeaningModelState.ModelMissing -> {
                        item {
                            ModelMissingCard(
                                folderPath = ms.folderPath,
                                fileName = ms.fileName
                            )
                        }
                    }
                    is MeaningModelState.Failed -> {
                        item {
                            ErrorCard(
                                onRetry = { onEvent(MeaningLabEvent.Compare) }
                            )
                        }
                    }
                    is MeaningModelState.Ready -> {
                        item {
                            InteractiveLabSection(
                                state = state,
                                onEvent = onEvent
                            )
                        }
                        item {
                            MeaningSummarySection(state = state)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeaningLabTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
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
                        contentDescription = stringResource(R.string.meaning_lab_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
                Text(
                    text = stringResource(R.string.meaning_lab_title),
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
private fun InteractiveLabSection(
    state: MeaningLabUiState,
    onEvent: (MeaningLabEvent) -> Unit,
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
                text = stringResource(R.string.meaning_lab_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = state.textA,
                onValueChange = { onEvent(MeaningLabEvent.TextAChanged(it)) },
                label = { Text(stringResource(R.string.meaning_lab_text_a)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = state.textB,
                onValueChange = { onEvent(MeaningLabEvent.TextBChanged(it)) },
                label = { Text(stringResource(R.string.meaning_lab_text_b)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                Button(
                    onClick = { onEvent(MeaningLabEvent.Compare) },
                    enabled = !state.comparing && state.textA.isNotBlank() && state.textB.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = Dimens.lg, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                ) {
                    if (state.comparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.meaning_lab_compare),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onEvent(MeaningLabEvent.LoadTestPairs) },
                    enabled = !state.comparing,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = Dimens.lg, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.meaning_lab_load_test_pairs),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (state.history.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Dimens.sm))
                Text(
                    text = stringResource(R.string.meaning_lab_history_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    state.history.forEach { item ->
                        ComparisonHistoryItem(
                            item = item,
                            onSetSame = { same -> onEvent(MeaningLabEvent.SetSame(item.id, same)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeaningSummarySection(
    state: MeaningLabUiState,
    modifier: Modifier = Modifier
) {
    if (state.lowestSame != null || state.highestDifferent != null || state.lastScore != null) {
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
                    text = "Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                state.lastScore?.let { score ->
                    Text(
                        text = "Last comparison result: %.4f".format(score),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                state.lowestSame?.let { item ->
                    Text(
                        text = "Lowest Same: \"${item.a}\" & \"${item.b}\" (%.4f)".format(item.score),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                state.highestDifferent?.let { item ->
                    Text(
                        text = "Highest Different: \"${item.a}\" & \"${item.b}\" (%.4f)".format(item.score),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonHistoryItem(
    item: ComparisonItem,
    onSetSame: (Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                    text = "Score: %.4f".format(item.score),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    FilterChip(
                        selected = item.same == true,
                        onClick = { onSetSame(if (item.same == true) null else true) },
                        label = { Text("Same") },
                        leadingIcon = if (item.same == true) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = item.same == false,
                        onClick = { onSetSame(if (item.same == false) null else false) },
                        label = { Text("Different") },
                        leadingIcon = if (item.same == false) {
                            { Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }
            Text(
                text = "A: ${item.a}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "B: ${item.b}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Meaning Lab Ready Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun MeaningLabReadyPreviewLight() {
    YaadTheme(darkTheme = false) {
        MeaningLabContent(
            state = MeaningLabUiState(),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Meaning Lab Ready Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MeaningLabReadyPreviewDark() {
    YaadTheme(darkTheme = true) {
        MeaningLabContent(
            state = MeaningLabUiState(),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Meaning Lab ModelMissing Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun MeaningLabModelMissingPreviewLight() {
    YaadTheme(darkTheme = false) {
        MeaningLabContent(
            state = MeaningLabUiState(modelState = MeaningModelState.ModelMissing("/sdcard/Download/", "model.tflite")),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Meaning Lab ModelMissing Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MeaningLabModelMissingPreviewDark() {
    YaadTheme(darkTheme = true) {
        MeaningLabContent(
            state = MeaningLabUiState(modelState = MeaningModelState.ModelMissing("/sdcard/Download/", "model.tflite")),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Meaning Lab Failed Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun MeaningLabFailedPreviewLight() {
    YaadTheme(darkTheme = false) {
        MeaningLabContent(
            state = MeaningLabUiState(modelState = MeaningModelState.Failed),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(name = "Meaning Lab Failed Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MeaningLabFailedPreviewDark() {
    YaadTheme(darkTheme = true) {
        MeaningLabContent(
            state = MeaningLabUiState(modelState = MeaningModelState.Failed),
            onEvent = {},
            onBackClick = {}
        )
    }
}
