// TEMP: replaced in step 4C
package com.example.yaad.feature.snap.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// TEMP: replaced in step 4C
@Composable
fun ReviewRoute(
    photoUri: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SnapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var started by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            viewModel.onEvent(SnapEvent.PhotoPicked(photoUri))
        }
    }

    if (uiState is SnapUiState.Idle && started) {
        onFinished()
    }

    if (uiState is SnapUiState.Saved) {
        onFinished()
    }

    Text(
        text = uiState.toString(),
        modifier = modifier
    )
}
