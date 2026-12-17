package com.example.yaad.feature.snap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    var showSizeLab by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val isDebuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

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

    val shownState = if (uiState is SnapUiState.Idle && !started) SnapUiState.Reading else uiState
    val photoPathForZoom = (shownState as? SnapUiState.Review)?.form?.photoPath ?: photoUri
    val showSizeLabAction = isDebuggable && (shownState is SnapUiState.Review || shownState is SnapUiState.Unreadable)

    ReviewContent(
        state = shownState,
        sourcePhotoUri = photoUri,
        showSizeLabAction = showSizeLabAction,
        onSizeLabClick = { showSizeLab = true },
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

    if (showSizeLab) {
        SizeLabSheetRoute(
            photoUri = photoUri,
            onDismiss = { showSizeLab = false }
        )
    }
}
