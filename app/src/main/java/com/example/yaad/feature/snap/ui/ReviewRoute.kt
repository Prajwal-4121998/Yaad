package com.example.yaad.feature.snap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ReviewRoute(
    photoUri: String,
    onFinished: (retake: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SnapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var started by rememberSaveable { mutableStateOf(false) }
    var showZoom by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            viewModel.onEvent(SnapEvent.PhotoPicked(photoUri))
        }
    }

    if (uiState is SnapUiState.Idle && started) {
        onFinished(false)
    }

    if (uiState is SnapUiState.Saved) {
        onFinished(false)
    }

    val photoPathForZoom = (uiState as? SnapUiState.Review)?.form?.photoPath ?: photoUri

    ReviewContent(
        state = uiState,
        sourcePhotoUri = photoUri,
        onEvent = viewModel::onEvent,
        onPhotoClick = { showZoom = true },
        onRetake = {
            viewModel.onEvent(SnapEvent.RetakeClicked)
            onFinished(true)
        },
        modifier = modifier
    )

    if (showZoom) {
        ZoomViewer(
            photoPathOrUri = photoPathForZoom,
            onDismiss = { showZoom = false }
        )
    }
}
