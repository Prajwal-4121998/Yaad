package com.example.yaad.feature.agent.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Assistant
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NotificationsActive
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import com.example.yaad.feature.agent.domain.ToolStep
import com.example.yaad.feature.agent.domain.ToolStepKind
import java.time.LocalDate

@Composable
fun AssistantRoute(
    onTasksClick: () -> Unit,
    onGoalsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssistantViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onEvent(AssistantEvent.NotificationResult(isGranted))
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
                AssistantEffect.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onEvent(
                            AssistantEvent.NotificationResult(
                                NotificationManagerCompat.from(context).areNotificationsEnabled()
                            )
                        )
                    }
                }
            }
        }
    }

    AssistantContent(
        state = uiState,
        canNotify = checkCanNotify(),
        onEvent = viewModel::onEvent,
        onTasksClick = onTasksClick,
        onGoalsClick = onGoalsClick,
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
fun AssistantContent(
    state: AssistantUiState,
    canNotify: Boolean,
    onEvent: (AssistantEvent) -> Unit,
    onTasksClick: () -> Unit,
    onGoalsClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AssistantTopBar(
                onTasksClick = onTasksClick,
                onGoalsClick = onGoalsClick
            )
        },
        bottomBar = {
            AssistantBottomInput(
                draft = state.draft,
                isWorking = state.working,
                isApprovalPending = state.pending != null,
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

                if (state.messages.isEmpty()) {
                    AssistantEmptyState(
                        onExampleChosen = { text ->
                            onEvent(AssistantEvent.DraftChanged(text))
                            onEvent(AssistantEvent.Send)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(state.messages.size, state.working, state.pending) {
                        if (state.messages.isNotEmpty()) {
                            listState.animateScrollToItem(state.messages.lastIndex)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            top = Dimens.xs,
                            bottom = Dimens.md
                        ),
                        verticalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        items(
                            items = state.messages
                        ) { message ->
                            AssistantMessageItem(
                                message = message
                            )
                        }

                        if (state.working && state.pending == null) {
                            item {
                                AssistantWorkingIndicator()
                            }
                        }
                    }
                }

                if (state.pending != null) {
                    ApprovalCard(
                        pending = state.pending,
                        canNotify = canNotify,
                        onEvent = onEvent,
                        modifier = Modifier.padding(bottom = Dimens.md)
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantTopBar(
    onTasksClick: () -> Unit,
    onGoalsClick: () -> Unit,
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.assistant_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    IconButton(
                        onClick = onTasksClick,
                        modifier = Modifier.size(Dimens.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = stringResource(R.string.assistant_tasks),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(Dimens.iconSizeMd)
                        )
                    }
                    IconButton(
                        onClick = onGoalsClick,
                        modifier = Modifier.size(Dimens.minTouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = stringResource(R.string.goals_title),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(Dimens.iconSizeMd)
                        )
                    }
                }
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
private fun AssistantEmptyState(
    onExampleChosen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val example1 = stringResource(R.string.assistant_example_1)
    val example2 = stringResource(R.string.assistant_example_2)
    val example3 = stringResource(R.string.assistant_example_3)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = Dimens.lg),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.Start
    ) {
        Column(
            modifier = Modifier.padding(bottom = Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Assistant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                }
            }

            Text(
                text = stringResource(R.string.assistant_empty_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            AssistantChipButton(
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                text = example1,
                onClick = { onExampleChosen(example1) }
            )
            AssistantChipButton(
                icon = Icons.Outlined.AddTask,
                text = example2,
                onClick = { onExampleChosen(example2) }
            )
            AssistantChipButton(
                icon = Icons.Outlined.NotificationsActive,
                text = example3,
                onClick = { onExampleChosen(example3) }
            )
        }
    }
}

@Composable
private fun AssistantChipButton(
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
private fun AssistantMessageItem(
    message: AssistantMessage,
    modifier: Modifier = Modifier
) {
    when (message) {
        is AssistantMessage.User -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
        is AssistantMessage.Steps -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.xs),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.steps.forEach { step ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = step.toIcon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(step.toTextRes()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        is AssistantMessage.Assistant -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!message.text.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(0.90f),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = Dimens.borderWidth,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md)
                        ) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (message.sentCount > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.ask_sent_count, message.sentCount, message.sentCount),
                        style = MaterialTheme.typography.labelSmall.merge(
                            TextStyle(fontFeatureSettings = "tnum")
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Dimens.xs)
                    )
                }
            }
        }
        is AssistantMessage.Failed -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth(0.90f)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.assistant_error_failed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        is AssistantMessage.NeedsMoreSteps -> {
            Text(
                text = stringResource(R.string.assistant_needs_more_steps),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier.padding(start = Dimens.xs)
            )
        }
    }
}

@Composable
private fun AssistantWorkingIndicator(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.assistant_working),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ApprovalCard(
    pending: PendingApproval,
    canNotify: Boolean,
    onEvent: (AssistantEvent) -> Unit,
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
                    text = stringResource(R.string.assistant_confirm_action),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = pending.action.toFormattedDescription(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                OutlinedButton(
                    onClick = { onEvent(AssistantEvent.Deny) },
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
                    onClick = { onEvent(AssistantEvent.Allow(canNotify)) },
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
private fun AssistantBottomInput(
    draft: String,
    isWorking: Boolean,
    isApprovalPending: Boolean,
    onEvent: (AssistantEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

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
        Row(
            modifier = Modifier
                .padding(horizontal = Dimens.pageMargin, vertical = Dimens.md)
                .defaultMinSize(minHeight = Dimens.minTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = Dimens.minTouchTarget),
                shape = CircleShape,
                color = if (isApprovalPending) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isApprovalPending) 0.4f else 1f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.lg),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val placeholderText = if (isApprovalPending) {
                        stringResource(R.string.assistant_placeholder_disabled)
                    } else {
                        stringResource(R.string.assistant_placeholder)
                    }

                    if (draft.isEmpty()) {
                        Text(
                            text = placeholderText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { onEvent(AssistantEvent.DraftChanged(it)) },
                        enabled = !isApprovalPending,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (isApprovalPending) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (draft.isNotBlank() && !isWorking && !isApprovalPending) {
                                    keyboardController?.hide()
                                    onEvent(AssistantEvent.Send)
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
                    onEvent(AssistantEvent.Send)
                },
                enabled = draft.isNotBlank() && !isWorking && !isApprovalPending,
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
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeTiny)
                    )
                    Text(
                        text = stringResource(R.string.assistant_send),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

// Previews
@Preview(name = "Assistant Empty Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AssistantEmptyPreviewLight() {
    YaadTheme(darkTheme = false) {
        AssistantContent(
            state = AssistantUiState(),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@Preview(name = "Assistant Empty Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AssistantEmptyPreviewDark() {
    YaadTheme(darkTheme = true) {
        AssistantContent(
            state = AssistantUiState(),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@Preview(name = "Assistant Conversation Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AssistantConversationPreviewLight() {
    val sampleMessages = listOf(
        AssistantMessage.User("What bills do I have? Also add a task to call the plumber."),
        AssistantMessage.Steps(
            listOf(
                ToolStep(ToolStepKind.SearchNotes, ToolOutcome.Done),
                ToolStep(ToolStepKind.CreateTask, ToolOutcome.Done)
            )
        ),
        AssistantMessage.Assistant(
            "You have one bill due on 22 Dec. I also added “Call the plumber” to your tasks.",
            sentCount = 3
        )
    )
    YaadTheme(darkTheme = false) {
        AssistantContent(
            state = AssistantUiState(messages = sampleMessages),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@Preview(name = "Assistant Working Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AssistantWorkingPreviewLight() {
    val sampleMessages = listOf(
        AssistantMessage.User("Remind me to pay the rent tomorrow at 9")
    )
    YaadTheme(darkTheme = false) {
        AssistantContent(
            state = AssistantUiState(messages = sampleMessages, working = true),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@Preview(name = "Assistant Approval Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AssistantApprovalPreviewLight() {
    val sampleMessages = listOf(
        AssistantMessage.User("Remind me to pay the rent tomorrow at 9"),
        AssistantMessage.Steps(
            listOf(
                ToolStep(ToolStepKind.SetReminder, ToolOutcome.Done)
            )
        )
    )
    val pending = PendingApproval(
        action = ToolAction.SetReminder("pay the rent", "2026-12-20 09:00"),
        needsNotifications = true
    )
    YaadTheme(darkTheme = false) {
        AssistantContent(
            state = AssistantUiState(messages = sampleMessages, pending = pending),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}

@Preview(name = "Assistant Error Light", device = "spec:width=390dp,height=884dp")
@Composable
private fun AssistantErrorPreviewLight() {
    val sampleMessages = listOf(
        AssistantMessage.User("What bills do I have?"),
        AssistantMessage.Failed
    )
    YaadTheme(darkTheme = false) {
        AssistantContent(
            state = AssistantUiState(messages = sampleMessages),
            canNotify = true,
            onEvent = {},
            onTasksClick = {},
            onGoalsClick = {},
            onOpenSettingsClick = {}
        )
    }
}
