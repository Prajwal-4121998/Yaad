package com.example.yaad.feature.snap.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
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

@Composable
fun SizeLabRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SizeLabViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickVisualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SizeLabEvent.PhotoPicked(uri.toString()))
        }
    }

    SizeLabContent(
        state = uiState,
        onPickPhoto = {
            pickVisualMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun SizeLabContent(
    state: SizeLabUiState,
    onPickPhoto: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(Dimens.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.meaning_lab_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.lab_size_lab_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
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
                    bottom = Dimens.listBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.lg)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.lab_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Button(
                        onClick = onPickPhoto,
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
                        Text(
                            text = stringResource(R.string.lab_pick_photo),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                when (state) {
                    is SizeLabUiState.Idle -> {
                        // Nothing extra
                    }
                    is SizeLabUiState.Running -> {
                        item {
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
                    }
                    is SizeLabUiState.Done -> {
                        items(state.results) { result ->
                            SizeResultCard(result = result)
                        }
                    }
                    is SizeLabUiState.Error -> {
                        item {
                            YaadStateMessage(
                                icon = Icons.Outlined.ErrorOutline,
                                title = stringResource(R.string.lab_error_title),
                                body = stringResource(R.string.lab_error_body),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeResultCard(
    result: SizeResult,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.lab_size_px, result.maxSide),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.lab_kb, result.kb),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (result.failed) {
                Text(
                    text = stringResource(R.string.lab_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tokensText = if (result.imageTokens != null) {
                        stringResource(R.string.lab_image_tokens, result.imageTokens)
                    } else {
                        stringResource(R.string.lab_image_tokens_na)
                    }
                    Text(
                        text = tokensText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.lab_time_ms, result.ms),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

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
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SizeLabContentIdlePreview() {
    YaadTheme {
        SizeLabContent(
            state = SizeLabUiState.Idle,
            onPickPhoto = {},
            onBackClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabContentRunningPreview() {
    YaadTheme {
        SizeLabContent(
            state = SizeLabUiState.Running,
            onPickPhoto = {},
            onBackClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabContentDonePreview() {
    YaadTheme {
        SizeLabContent(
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
            onPickPhoto = {},
            onBackClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun SizeLabContentErrorPreview() {
    YaadTheme {
        SizeLabContent(
            state = SizeLabUiState.Error,
            onPickPhoto = {},
            onBackClick = {}
        )
    }
}
