package com.example.yaad.feature.exam.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.Shapes
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.exam.domain.ExamCase
import com.example.yaad.feature.exam.domain.ExamReply
import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.Kind
import com.example.yaad.feature.exam.domain.ReportCard
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import com.example.yaad.feature.exam.domain.RunRecord
import com.example.yaad.feature.exam.domain.GradeVerdict

enum class ExamTab {
    EXAM,
    JUDGE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamContent(
    state: ExamUiState,
    onEvent: (ExamEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    judgeState: JudgeUiState = JudgeUiState(),
    onJudgeEvent: (JudgeEvent) -> Unit = {},
    selectedTab: ExamTab = ExamTab.EXAM,
    onTabSelected: (ExamTab) -> Unit = {},
    isDebug: Boolean = true
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(Dimens.topBarMinHeight)
                            .padding(horizontal = Dimens.pageMargin),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.size(Dimens.minTouchTarget)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.exam_back_content_description),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = stringResource(R.string.exam_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isDebug) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        CircleShape
                                    )
                                    .padding(
                                        horizontal = Dimens.badgeHorizontalPadding,
                                        vertical = Dimens.badgeVerticalPadding
                                    )
                            ) {
                                Text(
                                    text = stringResource(R.string.exam_debug_tag),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (isDebug) {
                    TabRow(
                        selectedTabIndex = selectedTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                thickness = Dimens.borderWidth
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Tab(
                            selected = selectedTab == ExamTab.EXAM,
                            onClick = { onTabSelected(ExamTab.EXAM) },
                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                                modifier = Modifier.padding(vertical = Dimens.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Assignment,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                                Text(
                                    text = stringResource(R.string.exam_tab_exam),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        Tab(
                            selected = selectedTab == ExamTab.JUDGE,
                            onClick = { onTabSelected(ExamTab.JUDGE) },
                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                                modifier = Modifier.padding(vertical = Dimens.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                                Text(
                                    text = stringResource(R.string.exam_tab_judge),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            ExamTab.EXAM -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(innerPadding)
                        .padding(horizontal = Dimens.pageMargin, vertical = Dimens.xl),
                    verticalArrangement = Arrangement.spacedBy(Dimens.section),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
            Column(
                modifier = Modifier.widthIn(max = Dimens.contentMaxWidth),
                verticalArrangement = Arrangement.spacedBy(Dimens.section)
            ) {
                // Controls section
                val runLabelDesc = stringResource(R.string.exam_run_label_content_description)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.label,
                        onValueChange = { onEvent(ExamEvent.LabelChanged(it)) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.exam_run_label_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        enabled = state.progress == null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = Dimens.textFieldMinHeight)
                            .semantics {
                                contentDescription = runLabelDesc
                            },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        shape = Shapes.extraSmall
                    )

                    val isRunning = state.progress != null
                    val hasErrors = (state.report?.errors ?: 0) > 0 || state.problem != null
                    val buttonText = if (hasErrors && !isRunning) {
                        stringResource(R.string.exam_retry_button)
                    } else {
                        stringResource(R.string.exam_run_button)
                    }
                    val buttonIcon = if (hasErrors && !isRunning) {
                        Icons.Outlined.Refresh
                    } else {
                        Icons.Outlined.PlayArrow
                    }

                    Button(
                        onClick = { onEvent(ExamEvent.RunTapped) },
                        enabled = !isRunning,
                        modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = buttonIcon,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                        Spacer(modifier = Modifier.width(Dimens.xs))
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Dynamic body based on state
                when {
                    state.progress != null -> {
                        // Running state
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { role = Role.Button },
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
                                val done = state.progress.done
                                val total = state.progress.total
                                val percent = if (total > 0) ((done * 100) / total) else 0

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.exam_progress_format, done, total),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.exam_progress_percent, percent),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { if (total > 0) done.toFloat() / total.toFloat() else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }
                    }

                    state.problem == ExamProblem.CRASH || (state.report?.errors ?: 0) > 0 -> {
                        // Run had errors / Crash state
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
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = YaadTheme.semanticColors.warningContainer),
                                    shape = Shapes.extraSmall
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Dimens.md),
                                        verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Warning,
                                                contentDescription = null,
                                                tint = YaadTheme.semanticColors.onWarningContainer,
                                                modifier = Modifier.size(Dimens.iconSizeTiny)
                                            )
                                            Text(
                                                text = if (state.problem == ExamProblem.CRASH) {
                                                    stringResource(R.string.exam_crash_title)
                                                } else {
                                                    stringResource(R.string.exam_run_errors_title)
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = YaadTheme.semanticColors.onWarningContainer
                                            )
                                        }
                                        Text(
                                            text = if (state.problem == ExamProblem.CRASH) {
                                                stringResource(R.string.exam_crash_body)
                                            } else {
                                                stringResource(R.string.exam_run_errors_body, state.report?.errors ?: 0)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = YaadTheme.semanticColors.onWarningContainer
                                        )
                                    }
                                }

                                if (state.report != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.surface,
                                                Shapes.extraSmall
                                            )
                                            .border(
                                                Dimens.borderWidth,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                Shapes.extraSmall
                                            )
                                            .padding(Dimens.md),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val answered = state.report.score + (state.report.failed - state.report.errors)
                                        Text(
                                            text = stringResource(
                                                R.string.exam_run_errors_summary,
                                                answered,
                                                state.report.total,
                                                state.report.errors
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { onEvent(ExamEvent.RunTapped) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(Dimens.iconSizeTiny)
                                            )
                                            Spacer(modifier = Modifier.width(Dimens.xs))
                                            Text(
                                                text = stringResource(R.string.exam_retry_button),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    state.report != null -> {
                        // Report state (with results, regressions, chart, etc.)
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
                                // Score & Median Time Card
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        Dimens.borderWidth,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    shape = Shapes.extraSmall
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Dimens.md),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.exam_score_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.exam_score_format,
                                                    state.report.score,
                                                    state.report.total
                                                ),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = stringResource(R.string.exam_median_time_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.exam_median_time_format,
                                                    state.report.medianMs / 1000.0f
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Kind Chips
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                                ) {
                                    Kind.entries.forEach { kind ->
                                        val (passed, total) = state.report.passedPerKind[kind] ?: Pair(0, 0)
                                        val percent = if (total > 0) (passed * 100) / total else 0
                                        val is100 = percent == 100

                                        Surface(
                                            shape = Shapes.extraSmall,
                                            color = if (is100) MaterialTheme.colorScheme.surfaceContainer else YaadTheme.semanticColors.warningContainer,
                                            border = if (is100) BorderStroke(
                                                Dimens.borderWidth,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            ) else null,
                                            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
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
                                                    imageVector = if (is100) Icons.Outlined.CheckCircle else Icons.Outlined.Warning,
                                                    contentDescription = null,
                                                    tint = if (is100) MaterialTheme.colorScheme.primary else YaadTheme.semanticColors.onWarningContainer,
                                                    modifier = Modifier.size(Dimens.iconSizeXs)
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.exam_kind_chip_format,
                                                        kind.toDisplayString(),
                                                        percent
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (is100) MaterialTheme.colorScheme.onSurface else YaadTheme.semanticColors.onWarningContainer
                                                )
                                            }
                                        }
                                    }
                                }

                                // Score per run Line Chart
                                if (state.history.isNotEmpty()) {
                                    ScoreChart(history = state.history)
                                }

                                // Regressions Section
                                if (state.regressionList.isNotEmpty()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(
                                            Dimens.borderWidth,
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                        ),
                                        shape = Shapes.extraSmall
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(Dimens.md),
                                            verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                                )
                                                Text(
                                                    text = stringResource(R.string.exam_regressions_title),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }

                                            state.regressionList.forEach { reg ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(
                                                            MaterialTheme.colorScheme.surfaceContainerLow,
                                                            Shapes.extraSmall
                                                        )
                                                        .padding(
                                                            horizontal = Dimens.md,
                                                            vertical = Dimens.sm
                                                        ),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = reg.case.question,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(Dimens.sm))
                                                    Text(
                                                        text = stringResource(R.string.exam_regressions_badge),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Failed questions section
                                val failedResults = state.results.filter { it.verdict != GradeVerdict.PASS }
                                if (failedResults.isNotEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.exam_failed_questions_title, failedResults.size),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        failedResults.forEach { result ->
                                            val isExpanded = state.expandedId == result.case.id
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                border = BorderStroke(
                                                    Dimens.borderWidth,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                ),
                                                shape = Shapes.extraSmall
                                            ) {
                                                Column {
                                                    Surface(
                                                        onClick = { onEvent(ExamEvent.RowTapped(result.case.id)) },
                                                        color = MaterialTheme.colorScheme.surface,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = Dimens.minTouchTarget)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(Dimens.md),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.Top
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                                                            ) {
                                                                Text(
                                                                    text = result.case.question,
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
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
                                                                        text = result.toSummaryString(),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = YaadTheme.semanticColors.warning
                                                                    )
                                                                }
                                                            }
                                                            Icon(
                                                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                                contentDescription = if (isExpanded) {
                                                                    stringResource(R.string.exam_collapse_row)
                                                                } else {
                                                                    stringResource(R.string.exam_expand_row)
                                                                },
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(Dimens.iconSizeMd)
                                                            )
                                                        }
                                                    }

                                                    if (isExpanded) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                                .padding(Dimens.md),
                                                            verticalArrangement = Arrangement.spacedBy(Dimens.md)
                                                        ) {
                                                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                                                                Text(
                                                                    text = stringResource(R.string.exam_full_reply_label),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    text = when (val reply = result.reply) {
                                                                        is ExamReply.Grounded -> reply.text
                                                                        is ExamReply.Refused -> "Refused (sent ${reply.sentCount} pieces to model)"
                                                                        is ExamReply.Failed -> "Failed / Error"
                                                                    },
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }

                                                            val pieces = when (val reply = result.reply) {
                                                                is ExamReply.Grounded -> reply.citedTitles
                                                                else -> emptyList()
                                                            }
                                                            if (pieces.isNotEmpty()) {
                                                                Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                                                                    Text(
                                                                        text = stringResource(R.string.exam_pieces_sent_label),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                    pieces.forEachIndexed { idx, title ->
                                                                        Surface(
                                                                            shape = Shapes.extraSmall,
                                                                            color = MaterialTheme.colorScheme.surface,
                                                                            border = BorderStroke(
                                                                                Dimens.borderWidth,
                                                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                                                            ),
                                                                            modifier = Modifier.fillMaxWidth()
                                                                        ) {
                                                                            Text(
                                                                                text = stringResource(
                                                                                    R.string.exam_pieces_sent_item_format,
                                                                                    idx + 1,
                                                                                    title
                                                                                ),
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                modifier = Modifier.padding(Dimens.sm)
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
                                    }
                                }

                                // All passed banner
                                if (state.report.failed == 0) {
                                    Surface(
                                        shape = Shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(Dimens.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(Dimens.iconSizeTiny)
                                            )
                                            Text(
                                                text = stringResource(R.string.exam_all_passed, state.report.total),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // First run / No history default empty card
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
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Assignment,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.exam_no_runs_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.exam_no_runs_body, 25),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    ExamTab.JUDGE -> {
        JudgeContent(
            state = judgeState,
            onEvent = onJudgeEvent,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}
}
}

@Composable
fun ScoreChart(
    history: List<RunRecord>,
    modifier: Modifier = Modifier
) {
    if (history.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val textStyleLabel = MaterialTheme.typography.labelSmall.copy(color = onSurfaceVariantColor, fontSize = 11.sp)
    val textStyleValue = MaterialTheme.typography.labelSmall.copy(color = onSurfaceColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)

    val chartDescription = stringResource(R.string.exam_chart_content_description)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimens.borderWidth, gridColor.copy(alpha = 0.4f), Shapes.extraSmall)
            .padding(Dimens.md),
        verticalArrangement = Arrangement.spacedBy(Dimens.xs)
    ) {
        Text(
            text = stringResource(R.string.exam_score_per_run_title),
            style = MaterialTheme.typography.labelSmall,
            color = onSurfaceVariantColor
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .semantics { contentDescription = chartDescription }
        ) {
            val width = size.width
            val height = size.height

            val leftPadding = 32.dp.toPx()
            val rightPadding = 16.dp.toPx()
            val topPadding = 20.dp.toPx()
            val bottomPadding = 24.dp.toPx()

            val chartW = width - leftPadding - rightPadding
            val chartH = height - topPadding - bottomPadding

            val maxScore = 25f

            val y25 = topPadding
            val y15 = topPadding + chartH * (1f - 15f / maxScore)
            val y0 = topPadding + chartH

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Gridline 25
            drawLine(
                color = gridColor,
                start = Offset(leftPadding, y25),
                end = Offset(width - rightPadding, y25),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
            // Gridline 15
            drawLine(
                color = gridColor,
                start = Offset(leftPadding, y15),
                end = Offset(width - rightPadding, y15),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
            // Gridline 0
            drawLine(
                color = gridColor,
                start = Offset(leftPadding, y0),
                end = Offset(width - rightPadding, y0),
                strokeWidth = 1.dp.toPx()
            )

            // Y-axis labels
            val text25 = textMeasurer.measure("25", textStyleLabel)
            drawText(text25, topLeft = Offset(leftPadding - text25.size.width - 6.dp.toPx(), y25 - text25.size.height / 2f))

            val text15 = textMeasurer.measure("15", textStyleLabel)
            drawText(text15, topLeft = Offset(leftPadding - text15.size.width - 6.dp.toPx(), y15 - text15.size.height / 2f))

            val count = history.size
            val points = history.mapIndexed { i, run ->
                val x = if (count == 1) {
                    leftPadding + chartW / 2f
                } else {
                    leftPadding + i * (chartW / (count - 1))
                }
                val yFraction = (run.score.coerceIn(0, 25).toFloat() / maxScore)
                val y = topPadding + chartH * (1f - yFraction)
                Offset(x, y)
            }

            if (count > 1) {
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            history.forEachIndexed { i, run ->
                val point = points[i]
                drawCircle(
                    color = primaryColor,
                    radius = 4.5.dp.toPx(),
                    center = point
                )

                val scoreText = textMeasurer.measure("${run.score}", textStyleValue)
                drawText(
                    scoreText,
                    topLeft = Offset(point.x - scoreText.size.width / 2f, point.y - scoreText.size.height - 4.dp.toPx())
                )

                val labelText = textMeasurer.measure(run.label, textStyleLabel)
                drawText(
                    labelText,
                    topLeft = Offset(point.x - labelText.size.width / 2f, y0 + 4.dp.toPx())
                )
            }
        }
    }
}

// Previews for each state (Light and Dark)

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewFirstRun() {
    YaadTheme {
        ExamContent(
            state = ExamUiState(),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewRunning() {
    YaadTheme {
        ExamContent(
            state = ExamUiState(
                label = "v3-chunk-600",
                progress = ExamProgress(done = 7, total = 25)
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewReportWithFailures() {
    val sampleCase = ExamCase("q1", "What is my Wi-Fi password?", Kind.ANSWER, listOf("password"), "Router sticker")
    val sampleResult = ExamResult(
        case = sampleCase,
        reply = ExamReply.Grounded("I couldn't find that in your notes.", emptyList(), 2),
        verdict = GradeVerdict.MISSING_WORDS,
        missingWords = listOf("password"),
        durationMs = 1200
    )
    val sampleReport = ReportCard(
        label = "v3-chunk-600",
        score = 21,
        total = 25,
        passedPerKind = mapOf(
            Kind.ANSWER to Pair(10, 10),
            Kind.NOT_IN_NOTES to Pair(8, 10),
            Kind.TRICKY to Pair(3, 5)
        ),
        medianMs = 1400,
        errors = 0,
        failed = 4
    )
    val history = listOf(
        RunRecord("v1", 1000L, 18, 25, 0, emptyList(), ""),
        RunRecord("v2", 2000L, 22, 25, 0, listOf("q1"), ""),
        RunRecord("v3", 3000L, 21, 25, 0, emptyList(), "")
    )
    YaadTheme {
        ExamContent(
            state = ExamUiState(
                label = "v3-chunk-600",
                report = sampleReport,
                results = listOf(sampleResult),
                regressionList = listOf(sampleResult),
                history = history
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewExpandedRow() {
    val sampleCase = ExamCase("q1", "What is my Wi-Fi password?", Kind.ANSWER, listOf("password"), "Router sticker")
    val sampleResult = ExamResult(
        case = sampleCase,
        reply = ExamReply.Grounded(
            "I searched your notes for Wi-Fi and router details, but I couldn't find a password saved there.",
            listOf("BESCOM bill — Consumer no. 441209…", "Sprint plan — Auth & API tasks…"),
            2
        ),
        verdict = GradeVerdict.MISSING_WORDS,
        missingWords = listOf("password"),
        durationMs = 1200
    )
    val sampleReport = ReportCard(
        label = "v3-chunk-600",
        score = 21,
        total = 25,
        passedPerKind = mapOf(
            Kind.ANSWER to Pair(10, 10),
            Kind.NOT_IN_NOTES to Pair(8, 10),
            Kind.TRICKY to Pair(3, 5)
        ),
        medianMs = 1400,
        errors = 0,
        failed = 1
    )
    YaadTheme {
        ExamContent(
            state = ExamUiState(
                label = "v3-chunk-600",
                report = sampleReport,
                results = listOf(sampleResult),
                expandedId = "q1"
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewAllPassed() {
    val sampleReport = ReportCard(
        label = "v3-chunk-600",
        score = 25,
        total = 25,
        passedPerKind = mapOf(
            Kind.ANSWER to Pair(10, 10),
            Kind.NOT_IN_NOTES to Pair(10, 10),
            Kind.TRICKY to Pair(5, 5)
        ),
        medianMs = 1200,
        errors = 0,
        failed = 0
    )
    YaadTheme {
        ExamContent(
            state = ExamUiState(
                label = "v3-chunk-600",
                report = sampleReport
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Preview(showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamPreviewRunErrors() {
    val sampleReport = ReportCard(
        label = "v3-chunk-600",
        score = 18,
        total = 25,
        passedPerKind = emptyMap(),
        medianMs = 1500,
        errors = 3,
        failed = 7
    )
    YaadTheme {
        ExamContent(
            state = ExamUiState(
                label = "v3-chunk-600",
                report = sampleReport
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}
