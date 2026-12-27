package com.example.yaad.feature.agent.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.yaad.R
import com.example.yaad.feature.agent.domain.ToolAction
import com.example.yaad.feature.agent.domain.ToolOutcome
import com.example.yaad.feature.agent.domain.ToolStep
import com.example.yaad.feature.agent.domain.ToolStepKind
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun ToolStep.toIcon(): ImageVector = when (kind) {
    ToolStepKind.SearchNotes -> Icons.Outlined.Search
    ToolStepKind.CreateTask -> when (outcome) {
        ToolOutcome.Done, ToolOutcome.AlreadyDone -> Icons.Outlined.CheckCircle
        ToolOutcome.Denied -> Icons.Outlined.Cancel
        ToolOutcome.Blocked -> Icons.Outlined.Block
        ToolOutcome.Failed -> Icons.Outlined.ErrorOutline
    }
    ToolStepKind.SetReminder -> when (outcome) {
        ToolOutcome.Done, ToolOutcome.AlreadyDone -> Icons.Outlined.NotificationsActive
        ToolOutcome.Denied -> Icons.Outlined.Cancel
        ToolOutcome.Blocked -> Icons.Outlined.Block
        ToolOutcome.Failed -> Icons.Outlined.ErrorOutline
    }
    ToolStepKind.ListTasks, ToolStepKind.MakePlan -> when (outcome) {
        ToolOutcome.Done, ToolOutcome.AlreadyDone -> Icons.Outlined.CheckCircle
        ToolOutcome.Denied -> Icons.Outlined.Cancel
        ToolOutcome.Blocked -> Icons.Outlined.Block
        ToolOutcome.Failed -> Icons.Outlined.ErrorOutline
    }
    ToolStepKind.Unknown -> Icons.Outlined.ErrorOutline
}

@StringRes
fun ToolStep.toTextRes(): Int = when (outcome) {
    ToolOutcome.Denied -> R.string.assistant_step_you_said_no
    ToolOutcome.Blocked -> R.string.assistant_step_blocked
    ToolOutcome.Failed -> R.string.assistant_step_failed
    ToolOutcome.AlreadyDone -> when (kind) {
        ToolStepKind.CreateTask -> R.string.assistant_step_task_already_existed
        ToolStepKind.SetReminder -> R.string.assistant_step_reminder_already_set
        else -> R.string.assistant_step_searched_notes
    }
    ToolOutcome.Done -> when (kind) {
        ToolStepKind.SearchNotes -> R.string.assistant_step_searched_notes
        ToolStepKind.CreateTask -> R.string.assistant_step_added_task
        ToolStepKind.SetReminder -> R.string.assistant_step_set_reminder
        ToolStepKind.ListTasks -> R.string.assistant_step_searched_notes
        ToolStepKind.MakePlan -> R.string.assistant_step_searched_notes
        ToolStepKind.Unknown -> R.string.assistant_step_failed
    }
}

@Composable
fun ToolAction.toFormattedDescription(): String = when (this) {
    is ToolAction.Search -> stringResource(R.string.assistant_action_search, query)
    is ToolAction.AddTask -> {
        if (due != null) {
            val dueStr = due.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            stringResource(R.string.assistant_action_add_task_due, title, dueStr)
        } else {
            stringResource(R.string.assistant_action_add_task, title)
        }
    }
    is ToolAction.SetReminder -> stringResource(R.string.assistant_action_set_reminder, message, whenText.toFormattedReminderString())
    ToolAction.ListTasks -> "List tasks"
    is ToolAction.ShowPlan -> "Plan: ${items.joinToString(", ")}"
}

fun String.toFormattedReminderString(
    locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault()
): String {
    val raw = this.trim()
    val normalized = if (raw.length > 10 && raw[10] == ' ') {
        raw.substring(0, 10) + 'T' + raw.substring(11)
    } else {
        raw
    }

    val zonedDateTime = try {
        ZonedDateTime.parse(normalized)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(normalized).atZoneSameInstant(zone)
        } catch (_: Exception) {
            try {
                Instant.parse(normalized).atZone(zone)
            } catch (_: Exception) {
                try {
                    LocalDateTime.parse(normalized).atZone(zone)
                } catch (_: Exception) {
                    null
                }
            }
        }
    } ?: return this

    val formatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy, h:mm a", locale).withZone(zonedDateTime.zone)
    return formatter.format(zonedDateTime)
}
