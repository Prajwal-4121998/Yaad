package com.example.yaad.feature.exam.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.Shapes
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.exam.domain.ExamCase
import com.example.yaad.feature.exam.domain.ExamNotes
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.ExamTraps
import com.example.yaad.feature.exam.domain.GradeVerdict
import com.example.yaad.feature.exam.domain.Kind
import com.example.yaad.feature.exam.domain.TrapResult
import com.example.yaad.feature.exam.domain.Verdict
import kotlin.math.roundToInt

@Composable
fun JudgeContent(
    state: JudgeUiState,
    onEvent: (JudgeEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.xl),
        verticalArrangement = Arrangement.spacedBy(Dimens.section),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = Dimens.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimens.section)
        ) {
            if (state.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.xs)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            // Section 1: Test the judge / Trap suite
            JudgeTestCard(state = state, onEvent = onEvent)

            // Section 2: Grade it yourself and results
            if (state.lastRunResults.isEmpty() || state.answeredResults.isEmpty()) {
                if (!state.isBusy) {
                    JudgeEmptyStateCard()
                }
            } else {
                GradeYourselfCard(state = state, onEvent = onEvent)
                RunJudgeCard(state = state, onEvent = onEvent)
                if (state.runJudgeDone) {
                    AgreementSummaryCard(state = state)
                }
            }
        }
    }
}

@Composable
private fun JudgeEmptyStateCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            Dimens.borderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        shape = Shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Text(
                text = stringResource(R.string.judge_empty_state_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.judge_empty_state_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun JudgeTestCard(
    state: JudgeUiState,
    onEvent: (JudgeEvent) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            Dimens.borderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        shape = Shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            if (state.trapResults.isEmpty() && state.testingTrapsProgress == null) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                    Text(
                        text = stringResource(R.string.judge_check_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.judge_check_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onEvent(JudgeEvent.TestJudge) },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Dimens.minTouchTarget),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeTiny)
                    )
                    Spacer(modifier = Modifier.width(Dimens.xs))
                    Text(
                        text = stringResource(R.string.judge_test_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                val headerStatusText = if (state.testingTrapsProgress != null) {
                    stringResource(
                        R.string.judge_testing_traps_progress,
                        state.testingTrapsProgress.first,
                        state.testingTrapsProgress.second
                    )
                } else {
                    stringResource(
                        R.string.judge_trap_caught_count,
                        state.trapResults.count { it.caught }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.judge_trap_suite_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = headerStatusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                    state.trapResults.forEachIndexed { index, trapResult ->
                        TrapItemRow(trapResult = trapResult, index = index)
                    }
                }
            }

            if (state.errorSection == JudgeErrorSection.TEST_TRAPS) {
                ErrorRetrySection(
                    onRetry = { onEvent(JudgeEvent.TestJudge) }
                )
            }
        }
    }
}

@Composable
private fun TrapItemRow(
    trapResult: TrapResult,
    index: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            Dimens.borderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        shape = Shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trapResult.trap.toTitleString(index),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                if (trapResult.verdict == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = Dimens.badgeHorizontalPadding,
                                vertical = Dimens.badgeVerticalPadding
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(Dimens.iconSizeXs)
                            )
                            Text(
                                text = stringResource(R.string.judge_not_judged),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (trapResult.caught) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = Dimens.badgeHorizontalPadding,
                                vertical = Dimens.badgeVerticalPadding
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(Dimens.iconSizeXs)
                            )
                            Text(
                                text = stringResource(R.string.judge_trap_caught),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    Surface(
                        color = YaadTheme.semanticColors.warningContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = Dimens.badgeHorizontalPadding,
                                vertical = Dimens.badgeVerticalPadding
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = YaadTheme.semanticColors.onWarningContainer,
                                modifier = Modifier.size(Dimens.iconSizeXs)
                            )
                            Text(
                                text = stringResource(R.string.judge_trap_missed),
                                style = MaterialTheme.typography.labelSmall,
                                color = YaadTheme.semanticColors.onWarningContainer
                            )
                        }
                    }
                }
            }

            val expectedStr = if (trapResult.trap.shouldPass) {
                stringResource(R.string.judge_pass)
            } else {
                stringResource(R.string.judge_fail)
            }
            val judgeStr = when {
                trapResult.verdict == null -> stringResource(R.string.judge_not_judged)
                trapResult.verdict.passed -> stringResource(R.string.judge_pass)
                else -> stringResource(R.string.judge_fail)
            }

            Text(
                text = stringResource(R.string.judge_trap_expected_judge_format, expectedStr, judgeStr),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (trapResult.verdict != null && trapResult.verdict.reason.isNotBlank()) {
                Text(
                    text = trapResult.verdict.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GradeYourselfCard(
    state: JudgeUiState,
    onEvent: (JudgeEvent) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            Dimens.borderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        shape = Shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            val total = state.answeredResults.size
            val currentCount = state.grades.size
            val isComplete = state.allCardsGraded

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.judge_grade_yourself_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.judge_card_progress_format,
                        if (isComplete) total else (currentCount + 1),
                        total
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isComplete) {
                val currentIndex = currentCount.coerceIn(0, total - 1)
                val currentResult = state.answeredResults[currentIndex]
                val groundedReply = currentResult.reply as? ExamReply.Grounded

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        Dimens.borderWidth,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    shape = Shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.md),
                        verticalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                            Text(
                                text = stringResource(R.string.judge_question_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentResult.case.question,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                            Text(
                                text = stringResource(R.string.judge_answer_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = groundedReply?.text ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = Shapes.extraSmall
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = Dimens.md,
                                    vertical = Dimens.sm
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(Dimens.iconSizeXs)
                                )
                                Text(
                                    text = stringResource(R.string.judge_hidden_until_finish),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Collapsible test notes
                        var showNotes by rememberSaveable { mutableStateOf(false) }
                        TextButton(
                            onClick = { showNotes = !showNotes },
                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = if (showNotes) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconSizeTiny)
                            )
                            Spacer(modifier = Modifier.width(Dimens.xs))
                            Text(
                                text = if (showNotes) {
                                    stringResource(R.string.judge_hide_test_notes)
                                } else {
                                    stringResource(R.string.judge_show_test_notes)
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (showNotes) {
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                                ExamNotes.notes.take(3).forEach { note ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = Shapes.extraSmall,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(Dimens.sm)) {
                                            Text(
                                                text = note.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = note.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    OutlinedButton(
                        onClick = { onEvent(JudgeEvent.Grade(currentIndex, false)) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = CircleShape,
                        border = BorderStroke(Dimens.borderWidth, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                        Spacer(modifier = Modifier.width(Dimens.xs))
                        Text(
                            text = stringResource(R.string.judge_fail),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = { onEvent(JudgeEvent.Grade(currentIndex, true)) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                        Spacer(modifier = Modifier.width(Dimens.xs))
                        Text(
                            text = stringResource(R.string.judge_pass),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = Shapes.medium,
                    border = BorderStroke(
                        Dimens.borderWidth,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeMd)
                        )
                        Text(
                            text = stringResource(R.string.judge_all_cards_graded, total),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RunJudgeCard(
    state: JudgeUiState,
    onEvent: (JudgeEvent) -> Unit
) {
    val canRun = !state.isBusy && state.allCardsGraded && state.allTrapsCaught

    val reasonText = when {
        state.runningJudgeProgress != null -> stringResource(
            R.string.judge_evaluating_progress,
            state.runningJudgeProgress.first,
            state.runningJudgeProgress.second
        )
        state.isBusy -> stringResource(R.string.judge_busy_reason)
        !state.allTrapsCaught -> stringResource(R.string.judge_disabled_traps_reason)
        !state.allCardsGraded -> stringResource(R.string.judge_disabled_cards_reason)
        else -> stringResource(R.string.judge_enabled_reason)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            Dimens.borderWidth,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        shape = Shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Text(
                text = reasonText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onEvent(JudgeEvent.RunJudge) },
                enabled = canRun,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Gavel,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Spacer(modifier = Modifier.width(Dimens.xs))
                Text(
                    text = stringResource(R.string.judge_run_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (state.errorSection == JudgeErrorSection.RUN_JUDGE) {
                ErrorRetrySection(
                    onRetry = { onEvent(JudgeEvent.RunJudge) }
                )
            }
        }
    }
}

@Composable
private fun ErrorRetrySection(
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = YaadTheme.semanticColors.warningContainer,
        shape = Shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = YaadTheme.semanticColors.onWarningContainer,
                    modifier = Modifier.size(Dimens.iconSizeXs)
                )
                Text(
                    text = stringResource(R.string.judge_error_too_many_failures),
                    style = MaterialTheme.typography.bodyMedium,
                    color = YaadTheme.semanticColors.onWarningContainer
                )
            }
            Spacer(modifier = Modifier.width(Dimens.xs))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
                shape = CircleShape,
                border = BorderStroke(Dimens.borderWidth, YaadTheme.semanticColors.onWarningContainer),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = YaadTheme.semanticColors.onWarningContainer
                )
            ) {
                Text(
                    text = stringResource(R.string.judge_retry_button),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun AgreementSummaryCard(
    state: JudgeUiState
) {
    val agreementRes = state.agreementResult ?: return
    val totalCompared = agreementRes.total
    val agreeCount = agreementRes.same
    val disagreementCount = agreementRes.judgeKinder + agreementRes.judgeHarsher
    val totalRunResults = state.lastRunResults.size.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.section)) {
        // Agreement summary box
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(
                Dimens.borderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            shape = Shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.lg),
                verticalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        Dimens.borderWidth,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    shape = Shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Scale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeLg)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.judge_agreement_header, agreeCount, totalCompared),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.judge_disagreements_format, disagreementCount, totalCompared),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Kinder list (User Fail, Judge Pass)
                val kinderItems = state.answeredResults.filterIndexed { index, _ ->
                    val mine = state.grades[index] == true
                    val judgeVerdict = state.judgedVerdicts.getOrNull(index)
                    judgeVerdict != null && !mine && judgeVerdict.passed
                }

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = YaadTheme.semanticColors.warning,
                            modifier = Modifier.size(Dimens.iconSizeXs)
                        )
                        Text(
                            text = stringResource(R.string.judge_was_kinder_header, kinderItems.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = YaadTheme.semanticColors.warning
                        )
                    }

                    if (kinderItems.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                Dimens.borderWidth,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            shape = Shapes.medium
                        ) {
                            Text(
                                text = stringResource(R.string.judge_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(Dimens.md)
                            )
                        }
                    } else {
                        kinderItems.forEach { res ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    Dimens.borderWidth,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                shape = Shapes.medium
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.md),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                ) {
                                    Text(
                                        text = res.case.question,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.judge_you_vs_judge_format,
                                            stringResource(R.string.judge_fail),
                                            stringResource(R.string.judge_pass)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Harder list (User Pass, Judge Fail)
                val harderItems = state.answeredResults.filterIndexed { index, _ ->
                    val mine = state.grades[index] == true
                    val judgeVerdict = state.judgedVerdicts.getOrNull(index)
                    judgeVerdict != null && mine && !judgeVerdict.passed
                }

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TrendingDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeXs)
                        )
                        Text(
                            text = stringResource(R.string.judge_was_harder_header, harderItems.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (harderItems.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                Dimens.borderWidth,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            shape = Shapes.medium
                        ) {
                            Text(
                                text = stringResource(R.string.judge_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(Dimens.md)
                            )
                        }
                    } else {
                        harderItems.forEach { res ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    Dimens.borderWidth,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                shape = Shapes.medium
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.md),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                ) {
                                    Text(
                                        text = res.case.question,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.judge_you_vs_judge_format,
                                            stringResource(R.string.judge_pass),
                                            stringResource(R.string.judge_fail)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scores comparison card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(
                Dimens.borderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            shape = Shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.lg),
                verticalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(Dimens.cardMinHeight),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            Dimens.borderWidth,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = Shapes.medium
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Dimens.md),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.judge_word_checks_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.judge_score_format,
                                    state.wordCheckScore ?: 0,
                                    totalRunResults
                                ),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(Dimens.cardMinHeight),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            Dimens.borderWidth,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        ),
                        shape = Shapes.medium
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Dimens.md),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.judge_with_judge_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(
                                    R.string.judge_score_format,
                                    state.withJudgeScore ?: 0,
                                    totalRunResults
                                ),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                val notJudged = state.notJudgedCount
                if (notJudged != null && notJudged > 0) {
                    Text(
                        text = stringResource(R.string.judge_not_judged_count, notJudged),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Caught answers list
                if (state.caughtAnswers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = YaadTheme.semanticColors.warning,
                                modifier = Modifier.size(Dimens.iconSizeXs)
                            )
                            Text(
                                text = stringResource(
                                    R.string.judge_caught_answers_header,
                                    state.caughtAnswers.size
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        state.caughtAnswers.forEach { caught ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    Dimens.borderWidth,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                shape = Shapes.medium
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.md),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                ) {
                                    Text(
                                        text = caught.question,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = caught.reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Judge Idle - Light", showBackground = true)
@Preview(name = "Judge Idle - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JudgeContentIdlePreview() {
    YaadTheme {
        Surface {
            JudgeContent(
                state = JudgeUiState(
                    lastRunResults = listOf(
                        ExamResult(
                            case = ExamCase("1", "Electricity bill?", Kind.ANSWER, listOf("1840"), cite = "Electricity bill"),
                            reply = ExamReply.Grounded("Rs 1840", listOf("Note 1"), sentCount = 1),
                            verdict = GradeVerdict.PASS,
                            missingWords = emptyList(),
                            durationMs = 1200
                        )
                    )
                ),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Judge Traps Tested - Light", showBackground = true)
@Preview(name = "Judge Traps Tested - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JudgeContentTrapsTestedPreview() {
    YaadTheme {
        Surface {
            val traps = ExamTraps.traps
            val trapResults = traps.mapIndexed { idx, trap ->
                TrapResult(trap, Verdict(reason = "Test reason", faithful = trap.shouldPass, answersIt = true, clear = true))
            }
            val sampleResults = (1..10).map { i ->
                ExamResult(
                    case = ExamCase("case_$i", "Question $i?", Kind.ANSWER, listOf("ans"), cite = "Note"),
                    reply = ExamReply.Grounded("Answer text $i", listOf("Note"), sentCount = 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 1000
                )
            }
            JudgeContent(
                state = JudgeUiState(
                    lastRunResults = sampleResults,
                    answeredResults = sampleResults,
                    trapResults = trapResults,
                    grades = mapOf(0 to true, 1 to false, 2 to true)
                ),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Judge Cards Graded - Light", showBackground = true)
@Preview(name = "Judge Cards Graded - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JudgeContentCardsGradedPreview() {
    YaadTheme {
        Surface {
            val traps = ExamTraps.traps
            val trapResults = traps.mapIndexed { idx, trap ->
                TrapResult(trap, Verdict(reason = "Reason", faithful = trap.shouldPass, answersIt = true, clear = true))
            }
            val sampleResults = (1..10).map { i ->
                ExamResult(
                    case = ExamCase("case_$i", "Question $i?", Kind.ANSWER, listOf("ans"), cite = "Note"),
                    reply = ExamReply.Grounded("Answer text $i", listOf("Note"), sentCount = 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 1000
                )
            }
            val allGrades = (0..9).associateWith { it % 2 == 0 }
            JudgeContent(
                state = JudgeUiState(
                    lastRunResults = sampleResults,
                    answeredResults = sampleResults,
                    trapResults = trapResults,
                    grades = allGrades
                ),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Judge Results - Light", showBackground = true)
@Preview(name = "Judge Results - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JudgeContentResultsPreview() {
    YaadTheme {
        Surface {
            val traps = ExamTraps.traps
            val trapResults = traps.mapIndexed { idx, trap ->
                TrapResult(trap, Verdict(reason = "Reason", faithful = trap.shouldPass, answersIt = true, clear = true))
            }
            val sampleResults = (1..10).map { i ->
                ExamResult(
                    case = ExamCase("case_$i", "Question $i?", Kind.ANSWER, listOf("ans"), cite = "Note"),
                    reply = ExamReply.Grounded("Answer text $i", listOf("Note"), sentCount = 1),
                    verdict = GradeVerdict.PASS,
                    missingWords = emptyList(),
                    durationMs = 1000
                )
            }
            val allGrades = (0..9).associateWith { it % 2 == 0 }
            val judgedVerdicts = sampleResults.map {
                Verdict(reason = "Reason", faithful = true, answersIt = true, clear = true)
            }
            JudgeContent(
                state = JudgeUiState(
                    lastRunResults = sampleResults,
                    answeredResults = sampleResults,
                    trapResults = trapResults,
                    judgedVerdicts = judgedVerdicts,
                    grades = allGrades,
                    runJudgeDone = true,
                    wordCheckScore = 8,
                    withJudgeScore = 8,
                    agreementResult = com.example.yaad.feature.exam.domain.AgreementResult(
                        total = 10,
                        same = 8,
                        percent = 80.0,
                        judgeKinder = 0,
                        judgeHarsher = 2,
                        notJudged = 0
                    ),
                    caughtAnswers = listOf(
                        CaughtAnswer("Question 1?", "Answer text 1", "Judge reason 1")
                    )
                ),
                onEvent = {}
            )
        }
    }
}
