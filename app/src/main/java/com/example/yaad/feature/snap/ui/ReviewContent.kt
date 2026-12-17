package com.example.yaad.feature.snap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewContent(
    state: SnapUiState,
    sourcePhotoUri: String,
    showSizeLabAction: Boolean,
    onSizeLabClick: () -> Unit,
    onEvent: (SnapEvent) -> Unit,
    onPhotoClick: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            if (state is SnapUiState.Review || state is SnapUiState.Unreadable) {
                ReviewHeader(
                    showSizeLabAction = showSizeLabAction,
                    onSizeLabClick = onSizeLabClick
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Dimens.contentMaxWidth)
            ) {
                when (state) {
                    is SnapUiState.Idle -> {
                        if (sourcePhotoUri.isNotBlank()) {
                            ReadingContent(
                                sourcePhotoUri = sourcePhotoUri,
                                onCancel = { onEvent(SnapEvent.DiscardClicked) }
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }
                    is SnapUiState.Saved -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                    is SnapUiState.Reading -> {
                        ReadingContent(
                            sourcePhotoUri = sourcePhotoUri,
                            onCancel = { onEvent(SnapEvent.DiscardClicked) }
                        )
                    }
                    is SnapUiState.Unreadable -> {
                        UnreadableContent(
                            onRetake = onRetake,
                            onDiscard = { onEvent(SnapEvent.DiscardClicked) }
                        )
                    }
                    is SnapUiState.Error -> {
                        ErrorContent(
                            reason = state.reason,
                            onTryAgain = { onEvent(SnapEvent.RetryClicked) },
                            onDiscard = { onEvent(SnapEvent.DiscardClicked) }
                        )
                    }
                    is SnapUiState.Review -> {
                        ReviewForm(
                            form = state.form,
                            unsure = state.unsure,
                            amountInvalid = state.amountInvalid,
                            saveFailed = state.saveFailed,
                            isSaving = state.isSaving,
                            onEvent = onEvent,
                            onPhotoClick = onPhotoClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewHeader(
    showSizeLabAction: Boolean,
    onSizeLabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = Dimens.pageMargin,
                end = Dimens.pageMargin,
                top = Dimens.xl,
                bottom = Dimens.md
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.review_title_screen),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showSizeLabAction) {
                IconButton(
                    onClick = onSizeLabClick,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = stringResource(R.string.lab_size_lab_description),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingContent(
    sourcePhotoUri: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val talkBackAnnounce = stringResource(R.string.snap_reading_talkback)
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = talkBackAnnounce
            }
    ) {
        if (sourcePhotoUri.isNotBlank()) {
            AsyncImage(
                model = sourcePhotoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(alpha = Dimens.photoDimAlpha)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = Dimens.scrimAlpha))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimens.pageMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(Dimens.iconContainerSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(Dimens.spinnerSize),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        strokeWidth = Dimens.spinnerStrokeWidth
                    )
                }
            }

            Text(
                text = stringResource(R.string.snap_reading_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Dimens.xl)
            )

            TextButton(
                onClick = onCancel,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .padding(top = Dimens.xl)
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
                    .padding(horizontal = Dimens.xl)
            ) {
                Text(
                    text = stringResource(R.string.review_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun UnreadableContent(
    onRetake: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val talkBackAnnounce = stringResource(R.string.snap_unreadable_talkback)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.pageMargin)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = talkBackAnnounce
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = YaadTheme.semanticColors.warningContainer,
            contentColor = YaadTheme.semanticColors.onWarningContainer,
            modifier = Modifier.size(Dimens.iconContainerSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.LightMode,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeLg),
                    tint = YaadTheme.semanticColors.onWarningContainer
                )
            }
        }

        Text(
            text = stringResource(R.string.snap_unreadable_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = Dimens.xl)
                .widthIn(max = Dimens.unreadableTextMaxWidth)
        )

        Column(
            modifier = Modifier
                .padding(top = Dimens.xl)
                .widthIn(max = Dimens.actionButtonsMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onRetake,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.review_retake),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            TextButton(
                onClick = onDiscard,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.review_discard),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ErrorContent(
    reason: PhotoReadFailure,
    onTryAgain: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = if (reason == PhotoReadFailure.NETWORK) {
        Icons.Outlined.WifiOff
    } else {
        Icons.Outlined.ErrorOutline
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.pageMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(Dimens.iconContainerSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeLg),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        Text(
            text = stringResource(reason.toMessageResId()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = Dimens.xl)
                .widthIn(max = Dimens.unreadableTextMaxWidth)
        )

        Column(
            modifier = Modifier
                .padding(top = Dimens.xl)
                .widthIn(max = Dimens.actionButtonsMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onTryAgain,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.review_try_again),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            TextButton(
                onClick = onDiscard,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.review_discard),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

// Previews
private val sampleForm = ReviewForm(
    kind = NoteKind.BILL,
    title = "BESCOM bill",
    text = "BESCOM Electricity Bill\nAccount ID: 4920184712",
    date = LocalDate.of(2023, 12, 18),
    amountText = "0",
    todosText = "Pay before 22 Dec",
    photoPath = null
)

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ReviewFormUnsurePreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Review(
                form = sampleForm,
                unsure = listOf("customer no.", "total")
            ),
            sourcePhotoUri = "",
            showSizeLabAction = true,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ReviewFormEmptyDateAmountPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Review(
                form = sampleForm.copy(date = null, amountText = ""),
                unsure = emptyList()
            ),
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ReviewFormErrorStatePreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Review(
                form = sampleForm,
                unsure = emptyList(),
                amountInvalid = true,
                saveFailed = true
            ),
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ReviewFormSavingPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Review(
                form = sampleForm,
                unsure = emptyList(),
                isSaving = true
            ),
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ReadingContentPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Reading,
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun UnreadableContentPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Unreadable,
            sourcePhotoUri = "",
            showSizeLabAction = true,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ErrorNetworkPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Error(PhotoReadFailure.NETWORK),
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp")
@Composable
private fun ErrorUnknownPreview() {
    YaadTheme {
        ReviewContent(
            state = SnapUiState.Error(PhotoReadFailure.UNKNOWN),
            sourcePhotoUri = "",
            showSizeLabAction = false,
            onSizeLabClick = {},
            onEvent = {},
            onPhotoClick = {},
            onRetake = {}
        )
    }
}
