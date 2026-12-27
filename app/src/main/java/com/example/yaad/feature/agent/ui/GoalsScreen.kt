package com.example.yaad.feature.agent.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome

@Composable
fun GoalsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onEvent(GoalsEvent.NotificationResult(isGranted))
    }

    fun checkCanNotify(): Boolean {
        val areEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            areEnabled && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            areEnabled
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                GoalsEffect.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onEvent(
                            GoalsEvent.NotificationResult(
                                NotificationManagerCompat.from(context).areNotificationsEnabled()
                            )
                        )
                    }
                }
            }
        }
    }

    BackHandler(enabled = true) {
        if (uiState.phase is GoalsPhase.Running) {
            viewModel.onEvent(GoalsEvent.Stop)
        } else {
            onBackClick()
        }
    }

    GoalsContent(
        state = uiState,
        canNotify = checkCanNotify(),
        onEvent = viewModel::onEvent,
        onBackClick = {
            if (uiState.phase is GoalsPhase.Running) {
                viewModel.onEvent(GoalsEvent.Stop)
            } else {
                onBackClick()
            }
        },
        onOpenSettingsClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
        },
        modifier = modifier
    )
}

@Composable
fun GoalsContent(
    state: GoalsState,
    canNotify: Boolean,
    onEvent: (GoalsEvent) -> Unit,
    onBackClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            GoalsTopBar(
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            GoalsBottomBar(
                state = state,
                canNotify = canNotify,
                onEvent = onEvent
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Dimens.contentMaxWidth)
                    .padding(horizontal = Dimens.pageMargin),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (state.notificationsBlocked) {
                    NotificationsBlockedBanner(
                        onOpenSettingsClick = onOpenSettingsClick,
                        modifier = Modifier.padding(top = Dimens.xs)
                    )
                }

                when (state.phase) {
                    is GoalsPhase.Idle -> {
                        GoalsIdleBody(
                            onEvent = onEvent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    is GoalsPhase.Running -> {
                        GoalsRunningBody(
                            state = state,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    is GoalsPhase.Finished -> {
                        GoalsFinishedBody(
                            state = state,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .defaultMinSize(minHeight = Dimens.topBarMinHeight)
                .padding(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.md,
                    bottom = Dimens.sm
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.goals_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
                Text(
                    text = stringResource(R.string.goals_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun NotificationsBlockedBanner(
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSizeSm)
            )
            Text(
                text = stringResource(R.string.assistant_notifications_blocked_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onOpenSettingsClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = PaddingValues(horizontal = Dimens.md, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
            ) {
                Text(
                    text = stringResource(R.string.assistant_open_settings),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun GoalsIdleBody(
    onEvent: (GoalsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val chip1Text = stringResource(R.string.goals_chip_1)
    val chip2Text = stringResource(R.string.goals_chip_2)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = Dimens.lg),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.goals_idle_helper),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimens.md)
        )

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            GoalsChipButton(
                icon = Icons.Outlined.CalendarToday,
                text = chip1Text,
                onClick = { onEvent(GoalsEvent.ChipTapped(chip1Text)) }
            )
            GoalsChipButton(
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                text = chip2Text,
                onClick = { onEvent(GoalsEvent.ChipTapped(chip2Text)) }
            )
        }
    }
}

@Composable
private fun GoalsChipButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = Dimens.minTouchTarget),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = Dimens.lg, vertical = Dimens.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.iconSizeXs)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun GoalsRunningBody(
    state: GoalsState,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.rows.size) {
        if (state.rows.isNotEmpty()) {
            listState.animateScrollToItem(state.rows.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            top = Dimens.xs,
            bottom = Dimens.md
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        if (state.plan.isNotEmpty()) {
            item {
                GoalsPlanCard(planItems = state.plan)
            }
        }

        items(
            items = state.rows
        ) { step ->
            GoalsTimelineItem(step = step)
        }
    }
}

@Composable
private fun GoalsPlanCard(
    planItems: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Text(
                text = stringResource(R.string.goals_plan_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.xs)
            ) {
                planItems.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Dimens.iconSizeXs)
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsTimelineItem(
    step: Step,
    modifier: Modifier = Modifier
) {
    when (step) {
        is Step.Calling -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        Icon(
                            imageVector = step.action.toGoalsIcon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                        Text(
                            text = step.action.toGoalsFormattedActionText(isCalling = true),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        is Step.Result -> {
            when (step.outcome) {
                ToolOutcome.Done -> {
                    Surface(
                        modifier = modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            Icon(
                                imageVector = step.action.toGoalsIcon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(Dimens.iconSizeTiny)
                            )
                            Text(
                                text = step.action.toGoalsFormattedActionText(isCalling = false),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                ToolOutcome.AlreadyDone -> {
                    Surface(
                        modifier = modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            Icon(
                                imageVector = step.action.toGoalsIcon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(Dimens.iconSizeTiny)
                            )
                            Text(
                                text = stringResource(R.string.goals_already_done),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                ToolOutcome.Denied, ToolOutcome.Blocked, ToolOutcome.Failed -> {
                    val warningColors = YaadTheme.semanticColors
                    val (icon, reasonRes) = when (step.outcome) {
                        ToolOutcome.Denied -> Pair(Icons.Outlined.Block, R.string.goals_reason_denied)
                        ToolOutcome.Blocked -> Pair(Icons.Outlined.Block, R.string.goals_reason_blocked)
                        ToolOutcome.Failed -> Pair(Icons.Outlined.Warning, R.string.goals_reason_failed)
                        else -> Pair(Icons.Outlined.Warning, R.string.goals_reason_failed)
                    }

                    Surface(
                        modifier = modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = Dimens.minTouchTarget)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = MaterialTheme.shapes.medium,
                        color = warningColors.warningContainer,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = warningColors.onWarningContainer.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = warningColors.onWarningContainer,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(Dimens.iconSizeTiny)
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = step.action.toGoalsFormattedActionText(isCalling = false),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = warningColors.onWarningContainer
                                )
                                Text(
                                    text = stringResource(reasonRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = warningColors.onWarningContainer
                                )
                            }
                        }
                    }
                }
            }
        }
        else -> {}
    }
}

@Composable
private fun GoalsFinishedBody(
    state: GoalsState,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            top = Dimens.xs,
            bottom = Dimens.md
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.md)
    ) {
        when (val final = state.final) {
            is GoalFinal.Answer -> {
                item {
                    GoalsSummaryCard(answerText = final.text)
                }
                item {
                    GoalsWhatReallyChangedCard(changes = state.changes)
                }
                item {
                    GoalsStepsAndTokensLine(stepsCount = state.stepsCount, tokens = state.tokens)
                }
            }
            is GoalFinal.Stopped -> {
                item {
                    GoalsStoppedBanner(reason = final.reason, stepsCount = state.stepsCount)
                }
                item {
                    GoalsWhatReallyChangedCard(changes = state.changes)
                }
                item {
                    GoalsStepsAndTokensLine(stepsCount = state.stepsCount, tokens = state.tokens)
                }
            }
            is GoalFinal.Cancelled -> {
                item {
                    GoalsCancelledCard()
                }
                item {
                    GoalsDoneSoFarCard(rows = state.rows)
                }
                if (state.changes.isNotEmpty()) {
                    item {
                        GoalsWhatReallyChangedCard(changes = state.changes)
                    }
                }
            }
            GoalFinal.None -> {}
        }
    }
}

@Composable
private fun GoalsSummaryCard(
    answerText: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Text(
                    text = stringResource(R.string.goals_summary_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!answerText.isNullOrBlank()) {
                Text(
                    text = answerText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun GoalsWhatReallyChangedCard(
    changes: List<ToolAction>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Text(
                text = stringResource(R.string.goals_what_really_changed_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (changes.isEmpty()) {
                Text(
                    text = stringResource(R.string.goals_nothing_changed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    changes.forEach { action ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = Dimens.minTouchTarget),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = Dimens.borderWidth,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                            ) {
                                Icon(
                                    imageVector = action.toGoalsIcon(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                                Text(
                                    text = action.toGoalsChangeText(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsStepsAndTokensLine(
    stepsCount: Int,
    tokens: Int,
    modifier: Modifier = Modifier
) {
    val stepsStr = pluralStringResource(R.plurals.goals_steps_count, stepsCount, stepsCount)
    val formattedStr = if (tokens > 0) {
        val tokensStr = pluralStringResource(R.plurals.goals_tokens_count, tokens, tokens)
        stringResource(R.string.goals_steps_tokens_format, stepsStr, tokensStr)
    } else {
        stepsStr
    }

    Text(
        text = formattedStr,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = Dimens.xs)
    )
}

@Composable
private fun GoalsStoppedBanner(
    reason: StopReason,
    stepsCount: Int,
    modifier: Modifier = Modifier
) {
    val warningColors = YaadTheme.semanticColors
    val (titleRes, bodyRes) = when (reason) {
        StopReason.MaxSteps -> Pair(R.string.goals_stopped_max_steps_title, R.string.goals_stopped_max_steps_body)
        StopReason.TokenLimit -> Pair(R.string.goals_stopped_token_limit_title, R.string.goals_stopped_token_limit_body)
        StopReason.Stuck -> Pair(R.string.goals_stopped_stuck_title, R.string.goals_stopped_stuck_body)
        StopReason.TooManyChanges -> Pair(R.string.goals_stopped_too_many_changes_title, R.string.goals_stopped_too_many_changes_body)
        StopReason.ModelUnavailable -> Pair(R.string.goals_stopped_model_unavailable_title, R.string.goals_stopped_model_unavailable_body)
    }

    val titleText = if (reason == StopReason.MaxSteps) {
        stringResource(titleRes, stepsCount)
    } else {
        stringResource(titleRes)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = warningColors.warningContainer,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = warningColors.onWarningContainer.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = warningColors.onWarningContainer,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    color = warningColors.onWarningContainer
                )
            }
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = warningColors.onWarningContainer
            )
        }
    }
}

@Composable
private fun GoalsCancelledCard(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.StopCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconSizeTiny)
            )
            Text(
                text = stringResource(R.string.goals_cancelled_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun GoalsDoneSoFarCard(
    rows: List<Step>,
    modifier: Modifier = Modifier
) {
    val completedSteps = rows.filterIsInstance<Step.Result>().filter { it.outcome == ToolOutcome.Done }

    if (completedSteps.isNotEmpty()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = Dimens.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(Dimens.lg),
                verticalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Text(
                    text = stringResource(R.string.goals_done_so_far_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    completedSteps.forEach { step ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = Dimens.minTouchTarget),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = Dimens.borderWidth,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                            ) {
                                Icon(
                                    imageVector = step.action.toGoalsIcon(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.iconSizeTiny)
                                )
                                Text(
                                    text = step.action.toGoalsFormattedActionText(isCalling = false),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsBottomBar(
    state: GoalsState,
    canNotify: Boolean,
    onEvent: (GoalsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin, vertical = Dimens.md),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            when (state.phase) {
                is GoalsPhase.Running -> {
                    OutlinedButton(
                        onClick = { onEvent(GoalsEvent.Stop) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = Dimens.minTouchTarget),
                        shape = CircleShape,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StopCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(Dimens.iconSizeTiny)
                            )
                            Text(
                                text = stringResource(R.string.goals_stop),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (state.pendingApproval != null) {
                        GoalsApprovalCard(
                            pending = state.pendingApproval,
                            canNotify = canNotify,
                            onEvent = onEvent
                        )
                    }
                }
                is GoalsPhase.Idle, is GoalsPhase.Finished -> {
                    GoalsInputRow(
                        draft = state.draft,
                        isRunning = false,
                        onEvent = onEvent
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalsApprovalCard(
    pending: PendingApproval,
    canNotify: Boolean,
    onEvent: (GoalsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Text(
                    text = stringResource(R.string.goals_ask_before_changing),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = pending.action.toGoalsFormattedActionText(isCalling = false),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                OutlinedButton(
                    onClick = { onEvent(GoalsEvent.Deny) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Dimens.minTouchTarget),
                    border = BorderStroke(
                        width = Dimens.borderWidth,
                        color = MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = stringResource(R.string.assistant_dont_allow),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = { onEvent(GoalsEvent.Allow(canNotify)) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Dimens.minTouchTarget),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.assistant_allow),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalsInputRow(
    draft: String,
    isRunning: Boolean,
    onEvent: (GoalsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = Dimens.minTouchTarget),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = Dimens.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.lg),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = stringResource(R.string.goals_input_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { onEvent(GoalsEvent.DraftChanged(it)) },
                    enabled = !isRunning,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draft.isNotBlank() && !isRunning) {
                                keyboardController?.hide()
                                onEvent(GoalsEvent.Start)
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = {
                keyboardController?.hide()
                onEvent(GoalsEvent.Start)
            },
            enabled = draft.isNotBlank() && !isRunning,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
            modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSizeTiny)
                )
                Text(
                    text = stringResource(R.string.goals_start),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ToolAction.toGoalsIcon(): ImageVector = when (this) {
    is ToolAction.Search -> Icons.Outlined.Search
    is ToolAction.AddTask -> Icons.Outlined.AddTask
    is ToolAction.SetReminder -> Icons.Outlined.NotificationsActive
    ToolAction.ListTasks -> Icons.Outlined.Checklist
    is ToolAction.ShowPlan -> Icons.Outlined.Description
}

@Composable
private fun ToolAction.toGoalsFormattedActionText(isCalling: Boolean): String = when (this) {
    is ToolAction.Search -> {
        if (isCalling) stringResource(R.string.goals_action_searching, query)
        else stringResource(R.string.goals_action_searched, query)
    }
    is ToolAction.AddTask -> {
        if (isCalling) {
            stringResource(R.string.goals_action_adding_task)
        } else if (due != null) {
            val dueStr = due.toFormattedTaskDateString()
            stringResource(R.string.goals_action_added_task_due, title, dueStr)
        } else {
            stringResource(R.string.goals_action_added_task, title)
        }
    }
    is ToolAction.SetReminder -> {
        if (isCalling) stringResource(R.string.goals_action_setting_reminder)
        else stringResource(R.string.goals_action_set_reminder, message, whenText.toFormattedReminderString())
    }
    ToolAction.ListTasks -> {
        if (isCalling) stringResource(R.string.goals_action_listing_tasks)
        else stringResource(R.string.goals_action_listed_tasks)
    }
    is ToolAction.ShowPlan -> {
        if (isCalling) stringResource(R.string.goals_action_planning)
        else stringResource(R.string.goals_action_planned)
    }
}

@Composable
private fun ToolAction.toGoalsChangeText(): String = when (this) {
    is ToolAction.AddTask -> {
        if (due != null) {
            val dueStr = due.toFormattedTaskDateString()
            stringResource(R.string.goals_change_added_task_due, title, dueStr)
        } else {
            stringResource(R.string.goals_change_added_task, title)
        }
    }
    is ToolAction.SetReminder -> {
        stringResource(R.string.goals_change_set_reminder, message, whenText.toFormattedReminderString())
    }
    is ToolAction.Search -> stringResource(R.string.goals_action_searched, query)
    ToolAction.ListTasks -> stringResource(R.string.goals_action_listed_tasks)
    is ToolAction.ShowPlan -> stringResource(R.string.goals_action_planned)
}

// Previews
@PreviewLightDark
@Composable
private fun GoalsIdlePreview() {
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Idle,
                draft = ""
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsRunningPreview() {
    val sampleRows = listOf(
        Step.Result(ToolAction.Search("electricity bill"), ToolOutcome.Done, false),
        Step.Result(ToolAction.AddTask("Pay electricity bill", null), ToolOutcome.Done, true),
        Step.Calling(ToolAction.SetReminder("Pay electricity bill", "27 Dec, 9:00 AM"))
    )
    val samplePlan = listOf(
        "Find recent bills in your notes",
        "Add a task for each unpaid bill",
        "Set a reminder before the due date"
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Running,
                plan = samplePlan,
                rows = sampleRows,
                stepsCount = 3
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsWaitingForApprovalPreview() {
    val sampleRows = listOf(
        Step.Result(ToolAction.Search("electricity bill"), ToolOutcome.Done, false),
        Step.Result(ToolAction.AddTask("Pay electricity bill", null), ToolOutcome.Done, true)
    )
    val pending = PendingApproval(
        action = ToolAction.SetReminder("Pay electricity bill", "27 Dec, 9:00 AM"),
        needsNotifications = true
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Running,
                rows = sampleRows,
                pendingApproval = pending,
                stepsCount = 2
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsFinishedWithChangesPreview() {
    val changes = listOf(
        ToolAction.AddTask("Pay electricity bill", null),
        ToolAction.SetReminder("Pay electricity bill", "27 Dec, 9:00 AM")
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Finished,
                final = GoalFinal.Answer("Found your electricity bill and added a task and reminder so you pay it on time."),
                changes = changes,
                stepsCount = 5,
                tokens = 6200
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsFinishedNoChangesPreview() {
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Finished,
                final = GoalFinal.Answer("Checked all your notes for this month. Every bill already has a task or is marked paid."),
                changes = emptyList(),
                stepsCount = 3,
                tokens = 2400
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsStoppedPreview() {
    val changes = listOf(
        ToolAction.AddTask("Pay electricity bill", null)
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Finished,
                final = GoalFinal.Stopped(StopReason.MaxSteps),
                changes = changes,
                stepsCount = 8,
                tokens = 8500
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsCancelledPreview() {
    val sampleRows = listOf(
        Step.Result(ToolAction.Search("electricity bill"), ToolOutcome.Done, false)
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Finished,
                final = GoalFinal.Cancelled,
                rows = sampleRows,
                stepsCount = 1
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun GoalsDeniedAndFailedPreview() {
    val sampleRows = listOf(
        Step.Result(ToolAction.SetReminder("Pay water bill", "27 Dec, 9:00 AM"), ToolOutcome.Denied, false),
        Step.Result(ToolAction.AddTask("Pay water bill", null), ToolOutcome.Failed, false)
    )
    YaadTheme {
        GoalsContent(
            state = GoalsState(
                phase = GoalsPhase.Running,
                rows = sampleRows,
                stepsCount = 2
            ),
            canNotify = true,
            onEvent = {},
            onBackClick = {},
            onOpenSettingsClick = {}
        )
    }
}
