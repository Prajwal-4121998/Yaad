package com.example.yaad.feature.notes.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.yaad.R
import com.example.yaad.feature.notes.domain.NoteKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@StringRes
fun NoteKind.toLabelRes(): Int = when (this) {
    NoteKind.BILL -> R.string.kind_bill
    NoteKind.INVITE -> R.string.kind_invite
    NoteKind.WHITEBOARD -> R.string.kind_whiteboard
    NoteKind.HANDWRITTEN -> R.string.kind_handwritten
    NoteKind.OTHER -> R.string.kind_other
}

fun NoteKind.toIcon(): ImageVector = when (this) {
    NoteKind.BILL -> Icons.AutoMirrored.Outlined.ReceiptLong
    NoteKind.INVITE -> Icons.Outlined.Mail
    NoteKind.WHITEBOARD -> Icons.Outlined.Dashboard
    NoteKind.HANDWRITTEN -> Icons.Outlined.Edit
    NoteKind.OTHER -> Icons.Outlined.Description
}

@Composable
fun NoteKind.containerColor(): Color = when (this) {
    NoteKind.BILL -> MaterialTheme.colorScheme.secondaryContainer
    NoteKind.INVITE -> MaterialTheme.colorScheme.primaryContainer
    NoteKind.WHITEBOARD -> MaterialTheme.colorScheme.tertiaryContainer
    NoteKind.HANDWRITTEN -> MaterialTheme.colorScheme.surfaceContainerHigh
    NoteKind.OTHER -> MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
fun NoteKind.contentColor(): Color = when (this) {
    NoteKind.BILL -> MaterialTheme.colorScheme.onSecondaryContainer
    NoteKind.INVITE -> MaterialTheme.colorScheme.onPrimaryContainer
    NoteKind.WHITEBOARD -> MaterialTheme.colorScheme.onTertiaryContainer
    NoteKind.HANDWRITTEN -> MaterialTheme.colorScheme.onSurface
    NoteKind.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
}

fun LocalDate.toFormattedMediumString(): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    return this.format(formatter)
}
