package com.example.yaad.feature.exam.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ExamRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDebug: Boolean = true,
    examViewModel: ExamViewModel = hiltViewModel(),
    judgeViewModel: JudgeViewModel = hiltViewModel()
) {
    val examUiState by examViewModel.uiState.collectAsStateWithLifecycle()
    val judgeUiState by judgeViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(ExamTab.EXAM) }

    ExamContent(
        state = examUiState,
        onEvent = examViewModel::onEvent,
        judgeState = judgeUiState,
        onJudgeEvent = judgeViewModel::onEvent,
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        isDebug = isDebug,
        onBackClick = onBackClick,
        modifier = modifier
    )
}
