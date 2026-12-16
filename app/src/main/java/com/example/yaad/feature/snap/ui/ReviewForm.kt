package com.example.yaad.feature.snap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.Shapes
import com.example.yaad.core.designsystem.theme.YaadTheme
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewForm(
    form: ReviewForm,
    unsure: List<String>,
    amountInvalid: Boolean,
    saveFailed: Boolean,
    isSaving: Boolean,
    onEvent: (SnapEvent) -> Unit,
    onPhotoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    if (showDatePicker) {
        val initialMillis = remember(form.date) {
            form.date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        datePickerState.selectedDateMillis?.let { ms ->
                            val selectedDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            onEvent(SnapEvent.DateChanged(selectedDate))
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val photoModel = remember(form.photoPath) {
        if (form.photoPath.isNullOrBlank()) {
            null
        } else if (form.photoPath.startsWith("content://") || form.photoPath.startsWith("file://")) {
            form.photoPath
        } else {
            File(form.photoPath)
        }
    }

    val photoDescription = stringResource(
        R.string.note_photo_description,
        form.title.ifBlank { stringResource(R.string.snap_photo_placeholder) }
    )
    val tapToZoomDesc = stringResource(R.string.review_tap_to_zoom_description)

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .imePadding()
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.lg),
        verticalArrangement = Arrangement.spacedBy(Dimens.lg)
    ) {
        // Photo thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.photoHeight)
                .clip(Shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(onClick = onPhotoClick)
                .semantics {
                    role = Role.Button
                    contentDescription = "$photoDescription, $tapToZoomDesc"
                }
        ) {
            if (photoModel != null) {
                AsyncImage(
                    model = photoModel,
                    contentDescription = photoDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = photoDescription,
                        modifier = Modifier.size(Dimens.iconContainerSize),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = Dimens.zoomOverlayAlpha),
                contentColor = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Dimens.md)
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = Dimens.zoomBadgeHeight)
                        .padding(horizontal = Dimens.md, vertical = Dimens.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.xs)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSizeXs),
                        tint = MaterialTheme.colorScheme.surface
                    )
                    Text(
                        text = stringResource(R.string.review_tap_to_zoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }

        // Warning card
        if (unsure.isNotEmpty()) {
            Card(
                shape = Shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = YaadTheme.semanticColors.warningContainer,
                    contentColor = YaadTheme.semanticColors.onWarningContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.lg),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        modifier = Modifier
                            .size(Dimens.iconSizeSm)
                            .padding(top = 2.dp),
                        tint = YaadTheme.semanticColors.onWarningContainer
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Dimens.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.review_please_check),
                            style = MaterialTheme.typography.labelLarge,
                            color = YaadTheme.semanticColors.onWarningContainer,
                            modifier = Modifier.semantics { heading() }
                        )
                        unsure.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "• ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YaadTheme.semanticColors.onWarningContainer
                                )
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YaadTheme.semanticColors.onWarningContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Title
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            Text(
                text = stringResource(R.string.review_label_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = form.title,
                onValueChange = { onEvent(SnapEvent.TitleChanged(it)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = Shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.textFieldMinHeight)
            )
        }

        // Date
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            Text(
                text = stringResource(R.string.review_label_date),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val formattedDate = remember(form.date) {
                form.date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) ?: ""
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = formattedDate,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.review_no_date),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = Shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showDatePicker = true },
                    shape = Shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(Dimens.minTouchTarget)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = stringResource(R.string.review_choose_date),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.iconSizeSm)
                        )
                    }
                }
                if (form.date != null) {
                    Surface(
                        onClick = { onEvent(SnapEvent.DateChanged(null)) },
                        shape = Shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(Dimens.minTouchTarget)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.review_clear_date),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(Dimens.iconSizeSm)
                            )
                        }
                    }
                }
            }
        }

        // Amount
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            Text(
                text = stringResource(R.string.review_label_amount),
                style = MaterialTheme.typography.labelMedium,
                color = if (amountInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = form.amountText,
                onValueChange = { onEvent(SnapEvent.AmountChanged(it)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.review_no_amount),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = amountInvalid,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = Shapes.medium,
                trailingIcon = if (amountInvalid) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(Dimens.iconSizeTiny)
                        )
                    }
                } else null,
                supportingText = if (amountInvalid) {
                    {
                        Text(
                            text = stringResource(R.string.review_amount_error),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    errorBorderColor = MaterialTheme.colorScheme.error,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.textFieldMinHeight)
            )
        }

        // To-dos
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            Text(
                text = stringResource(R.string.review_label_todos),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = form.todosText,
                onValueChange = { onEvent(SnapEvent.TodosChanged(it)) },
                minLines = 2,
                supportingText = {
                    Text(
                        text = stringResource(R.string.review_todos_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = Shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.textAreaMinHeightShort)
            )
        }

        // Text
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
            Text(
                text = stringResource(R.string.review_label_text),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = form.text,
                onValueChange = { onEvent(SnapEvent.TextChanged(it)) },
                minLines = 4,
                shape = Shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.textAreaMinHeightLong)
            )
        }

        if (saveFailed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(Dimens.iconSizeSm)
                )
                Text(
                    text = stringResource(R.string.review_save_failed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Text(
            text = stringResource(R.string.review_disclaimer),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.xs)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            modifier = Modifier.padding(top = Dimens.xs)
        ) {
            Button(
                onClick = { onEvent(SnapEvent.SaveClicked) },
                enabled = !isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(Dimens.iconSizeMd),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.review_save),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            TextButton(
                onClick = { onEvent(SnapEvent.DiscardClicked) },
                enabled = !isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Dimens.minTouchTarget)
            ) {
                Text(
                    text = stringResource(R.string.review_discard),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
