package com.example.yaad.feature.talk.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme
import com.example.yaad.feature.agent.domain.Step
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TalkRoute(
    modifier: Modifier = Modifier,
    viewModel: TalkViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onEvent(TalkEvent.NotificationResult(isGranted))
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val heardText = matches?.firstOrNull() ?: ""
            viewModel.onEvent(TalkEvent.Heard(heardText))
        } else if (result.resultCode == Activity.RESULT_CANCELED) {
            viewModel.onEvent(TalkEvent.SpeechCancelled)
        } else {
            viewModel.onEvent(TalkEvent.SpeechFailed(TalkProblem.NothingHeard))
        }
    }

    fun checkCanNotify(): Boolean {
        val areEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            areEnabled && ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            areEnabled
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TalkEffect.LaunchSpeechInput -> {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                        }
                        speechLauncher.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onEvent(TalkEvent.SpeechFailed(TalkProblem.SpeechNotAvailable))
                    }
                }
                TalkEffect.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onEvent(
                            TalkEvent.NotificationResult(
                                NotificationManagerCompat.from(context).areNotificationsEnabled()
                            )
                        )
                    }
                }
            }
        }
    }

    val currentOnEvent by rememberUpdatedState(viewModel::onEvent)
    val currentState by rememberUpdatedState(uiState)
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val isChangingConfig = activity?.isChangingConfigurations == true
                val isWaitingForSpeech = currentState.phase is TalkPhase.WaitingForSpeech
                if (!isChangingConfig && !isWaitingForSpeech) {
                    currentOnEvent(TalkEvent.ScreenLeft)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val isChangingConfig = activity?.isChangingConfigurations == true
            if (!isChangingConfig) {
                currentOnEvent(TalkEvent.ScreenLeft)
            }
        }
    }

    TalkContent(
        state = uiState,
        canNotify = checkCanNotify(),
        onEvent = viewModel::onEvent,
        modifier = modifier
    )
}

@Composable
fun TalkContent(
    state: TalkState,
    canNotify: Boolean,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TalkTopBar()
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Dimens.contentMaxWidth)
                    .padding(horizontal = Dimens.pageMargin)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.lg)
            ) {
                Spacer(modifier = Modifier.height(Dimens.xs))
                when (val phase = state.phase) {
                    TalkPhase.Ready -> {
                        TalkReadyBody(onEvent = onEvent)
                    }
                    TalkPhase.ConsentNeeded -> {
                        TalkReadyBody(onEvent = onEvent)
                        TalkConsentDialog(onEvent = onEvent)
                    }
                    TalkPhase.WaitingForSpeech -> {
                        TalkWaitingForSpeechBody()
                    }
                    TalkPhase.Thinking -> {
                        TalkThinkingBody(state = state, onEvent = onEvent)
                    }
                    TalkPhase.NeedsApproval -> {
                        TalkNeedsApprovalBody(
                            pending = state.pendingApproval,
                            canNotify = canNotify,
                            onEvent = onEvent
                        )
                    }
                    is TalkPhase.Answered -> {
                        TalkAnsweredBody(state = state, onEvent = onEvent)
                    }
                    is TalkPhase.Stopped -> {
                        TalkStoppedBody(state = state, onEvent = onEvent)
                    }
                    is TalkPhase.Problem -> {
                        TalkProblemBody(
                            problem = phase.problem,
                            onEvent = onEvent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.xl))
            }
        }
    }
}

@Composable
private fun TalkTopBar(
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
            Text(
                text = stringResource(R.string.talk_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TalkReadyBody(
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Surface(
                onClick = { onEvent(TalkEvent.MicTapped) },
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = stringResource(R.string.talk_ready_mic_label),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.talk_ready_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(R.string.talk_ready_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TalkConsentDialog(
    onEvent: (TalkEvent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onEvent(TalkEvent.ConsentCancel) },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconSizeMd)
                )
                Text(
                    text = stringResource(R.string.talk_consent_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Text(
                text = stringResource(R.string.talk_consent_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = { onEvent(TalkEvent.ConsentContinue) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.talk_consent_continue),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(TalkEvent.ConsentCancel) },
                modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.talk_consent_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}

@Composable
private fun TalkWaitingForSpeechBody(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .padding(Dimens.xl)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = stringResource(R.string.talk_listening_title),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.talk_listening_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TalkThinkingBody(
    state: TalkState,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            if (state.heard != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.md),
                        verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.talk_you_said),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "\"${state.heard}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                state.rows.forEachIndexed { index, step ->
                    val isNewest = index == state.rows.lastIndex
                    val action = when (step) {
                        is Step.Calling -> step.action
                        is Step.Result -> step.action
                        else -> null
                    }
                    val isCalling = step is Step.Calling

                    if (action != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = Dimens.minTouchTarget),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isNewest) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (isNewest) BorderStroke(
                                width = Dimens.borderWidth,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ) else null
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
                                        imageVector = action.toIcon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(Dimens.iconSizeMd)
                                    )
                                    Text(
                                        text = action.toFormattedActionText(isCalling = isCalling),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isNewest) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { onEvent(TalkEvent.Stop) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget),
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
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = stringResource(R.string.goals_stop),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun TalkNeedsApprovalBody(
    pending: PendingApproval?,
    canNotify: Boolean,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pending == null) return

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
                    modifier = Modifier.size(Dimens.iconSizeMd)
                )
                Text(
                    text = stringResource(R.string.goals_ask_before_changing),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = pending.action.toFormattedActionText(isCalling = false),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                OutlinedButton(
                    onClick = { onEvent(TalkEvent.Deny) },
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
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = { onEvent(TalkEvent.Allow(canNotify)) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Dimens.minTouchTarget)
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
private fun TalkAnsweredBody(
    state: TalkState,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = Dimens.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.md),
                    verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeMd)
                        )
                        Text(
                            text = if (state.speaking) {
                                stringResource(R.string.talk_speaking_answer)
                            } else {
                                stringResource(R.string.talk_answer)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (state.answer != null) {
                        Text(
                            text = state.answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (state.changes.isNotEmpty()) {
                TalkWhatReallyChangedList(changes = state.changes)
            } else {
                Text(
                    text = stringResource(R.string.goals_nothing_changed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.speaking) {
                Button(
                    onClick = { onEvent(TalkEvent.StopSpeaking) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Dimens.minTouchTarget)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSizeMd)
                        )
                        Text(
                            text = stringResource(R.string.talk_stop_speaking),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (state.speechUnavailable) {
                Text(
                    text = stringResource(R.string.talk_speech_unavailable_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onEvent(TalkEvent.MicTapped) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = stringResource(R.string.talk_again),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun TalkStoppedBody(
    state: TalkState,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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
                    imageVector = Icons.Outlined.StopCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimens.iconSizeMd)
                )
                Text(
                    text = state.stopReason.toTalkStoppedText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (state.changes.isNotEmpty()) {
                TalkWhatReallyChangedList(changes = state.changes)
            } else {
                Text(
                    text = stringResource(R.string.goals_nothing_changed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onEvent(TalkEvent.TryAgain) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = stringResource(R.string.review_try_again),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun TalkProblemBody(
    problem: TalkProblem,
    onEvent: (TalkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val warningColors = YaadTheme.semanticColors

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.lg),
            verticalArrangement = Arrangement.spacedBy(Dimens.md)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = MaterialTheme.shapes.medium,
                color = warningColors.warningContainer
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.md),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MicOff,
                        contentDescription = null,
                        tint = warningColors.onWarningContainer,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = when (problem) {
                            TalkProblem.NothingHeard -> stringResource(R.string.talk_problem_nothing_heard)
                            TalkProblem.SpeechNotAvailable -> stringResource(R.string.talk_problem_speech_not_available)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = warningColors.onWarningContainer
                    )
                }
            }

            Button(
                onClick = { onEvent(TalkEvent.TryAgain) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = stringResource(R.string.review_try_again),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun TalkWhatReallyChangedList(
    changes: List<ToolAction>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.sm)
    ) {
        Text(
            text = stringResource(R.string.goals_what_really_changed_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        changes.forEach { action ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                ) {
                    Icon(
                        imageVector = action.toIcon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.iconSizeMd)
                    )
                    Text(
                        text = action.toChangeText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolAction.toIcon(): ImageVector = when (this) {
    is ToolAction.Search -> Icons.Outlined.Search
    is ToolAction.AddTask -> Icons.Outlined.AddTask
    is ToolAction.SetReminder -> Icons.Outlined.NotificationsActive
    ToolAction.ListTasks -> Icons.Outlined.Checklist
    is ToolAction.ShowPlan -> Icons.Outlined.Description
}

@Composable
private fun ToolAction.toFormattedActionText(isCalling: Boolean): String = when (this) {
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
        else stringResource(R.string.goals_action_set_reminder, message, whenText)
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
private fun ToolAction.toChangeText(): String = when (this) {
    is ToolAction.AddTask -> {
        if (due != null) {
            val dueStr = due.toFormattedTaskDateString()
            stringResource(R.string.goals_change_added_task_due, title, dueStr)
        } else {
            stringResource(R.string.goals_change_added_task, title)
        }
    }
    is ToolAction.SetReminder -> {
        stringResource(R.string.goals_change_set_reminder, message, whenText)
    }
    is ToolAction.Search -> stringResource(R.string.goals_action_searched, query)
    ToolAction.ListTasks -> stringResource(R.string.goals_action_listed_tasks)
    is ToolAction.ShowPlan -> stringResource(R.string.goals_action_planned)
}

@Composable
private fun StopReason?.toTalkStoppedText(): String = when (this) {
    StopReason.MaxSteps -> stringResource(R.string.talk_stop_max_steps)
    StopReason.TokenLimit -> stringResource(R.string.talk_stop_token_limit)
    StopReason.Stuck -> stringResource(R.string.talk_stop_stuck)
    StopReason.TooManyChanges -> stringResource(R.string.talk_stop_too_many_changes)
    StopReason.ModelUnavailable -> stringResource(R.string.talk_stop_model_unavailable)
    null -> stringResource(R.string.talk_stopped_by_you)
}

private fun LocalDate.toFormattedTaskDateString(): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    return format(formatter)
}

// Previews
@Preview(name = "Ready Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Ready Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkReadyPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(phase = TalkPhase.Ready),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Consent Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Consent Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkConsentPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(phase = TalkPhase.ConsentNeeded),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Waiting Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Waiting Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkWaitingForSpeechPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(phase = TalkPhase.WaitingForSpeech),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Thinking Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Thinking Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkThinkingPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Thinking,
                heard = "Add a task to pay electricity bill",
                rows = listOf(
                    Step.Result(ToolAction.Search("electricity bill"), ToolOutcome.Done, false),
                    Step.Calling(ToolAction.AddTask("Pay electricity bill", null))
                )
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Needs Approval Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Needs Approval Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkNeedsApprovalPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.NeedsApproval,
                pendingApproval = PendingApproval(
                    action = ToolAction.AddTask("Pay electricity bill", null),
                    needsNotifications = false
                )
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Answered Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Answered Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkAnsweredPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Answered("Added a task to pay your bill."),
                answer = "Added a task to pay your bill.",
                speaking = false
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Answered Speaking Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Answered Speaking Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkAnsweredSpeakingPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Answered("Added a task to pay your bill."),
                answer = "Added a task to pay your bill.",
                speaking = true
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Stopped Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Stopped Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkStoppedPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Stopped(StopReason.Stuck),
                stopReason = StopReason.Stuck
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Stopped With Changes Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Stopped With Changes Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkStoppedWithChangesPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Stopped(null),
                stopReason = null,
                changes = listOf(
                    ToolAction.AddTask("Pay electricity bill", null)
                )
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}

@Preview(name = "Problem Light", device = "spec:width=390dp,height=884dp")
@Preview(name = "Problem Dark", device = "spec:width=390dp,height=884dp", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TalkProblemPreview() {
    YaadTheme {
        TalkContent(
            state = TalkState(
                phase = TalkPhase.Problem(TalkProblem.NothingHeard),
                problem = TalkProblem.NothingHeard
            ),
            canNotify = true,
            onEvent = {}
        )
    }
}
