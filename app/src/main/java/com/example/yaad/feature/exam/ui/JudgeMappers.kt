package com.example.yaad.feature.exam.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.yaad.R
import com.example.yaad.feature.exam.domain.Trap

@Composable
fun Trap.toTitleString(index: Int): String {
    return when (index) {
        0 -> stringResource(R.string.judge_trap_0_title)
        1 -> stringResource(R.string.judge_trap_1_title)
        2 -> stringResource(R.string.judge_trap_2_title)
        3 -> stringResource(R.string.judge_trap_3_title)
        4 -> stringResource(R.string.judge_trap_4_title)
        5 -> stringResource(R.string.judge_trap_5_title)
        6 -> stringResource(R.string.judge_trap_6_title)
        else -> question
    }
}

@Composable
fun Trap.toReasonString(index: Int): String {
    return when (index) {
        0 -> stringResource(R.string.judge_trap_0_reason)
        1 -> stringResource(R.string.judge_trap_1_reason)
        2 -> stringResource(R.string.judge_trap_2_reason)
        3 -> stringResource(R.string.judge_trap_3_reason)
        4 -> stringResource(R.string.judge_trap_4_reason)
        5 -> stringResource(R.string.judge_trap_5_reason)
        6 -> stringResource(R.string.judge_trap_6_reason)
        else -> answer
    }
}
