package com.example.yaad.feature.exam.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun JudgeRoute(
    modifier: Modifier = Modifier,
    viewModel: JudgeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    JudgeContent(
        state = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}
