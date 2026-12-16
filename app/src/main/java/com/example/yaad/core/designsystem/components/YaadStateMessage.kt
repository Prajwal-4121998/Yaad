package com.example.yaad.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.yaad.core.designsystem.theme.Dimens

@Composable
fun EmptyIllustration(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.size(Dimens.emptyIllustrationSize)) {
        val scale = size.width / 140f
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            val stroke = Stroke(width = 2.2f, cap = StrokeCap.Round)

            // Viewfinder corners
            drawPath(
                path = Path().apply {
                    moveTo(22f, 42f)
                    lineTo(22f, 28f)
                    quadraticTo(22f, 22f, 28f, 22f)
                    lineTo(42f, 22f)
                },
                color = color,
                style = stroke
            )
            drawPath(
                path = Path().apply {
                    moveTo(98f, 22f)
                    lineTo(112f, 22f)
                    quadraticTo(118f, 22f, 118f, 28f)
                    lineTo(118f, 42f)
                },
                color = color,
                style = stroke
            )
            drawPath(
                path = Path().apply {
                    moveTo(118f, 98f)
                    lineTo(118f, 112f)
                    quadraticTo(118f, 118f, 112f, 118f)
                    lineTo(98f, 118f)
                },
                color = color,
                style = stroke
            )
            drawPath(
                path = Path().apply {
                    moveTo(42f, 118f)
                    lineTo(28f, 118f)
                    quadraticTo(22f, 118f, 22f, 112f)
                    lineTo(22f, 98f)
                },
                color = color,
                style = stroke
            )

            // Paper note card inside
            drawRoundRect(
                color = color,
                topLeft = Offset(40f, 38f),
                size = Size(60f, 68f),
                cornerRadius = CornerRadius(8f, 8f),
                style = stroke
            )

            // Lines inside
            drawLine(color = color, start = Offset(52f, 56f), end = Offset(88f, 56f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(52f, 70f), end = Offset(82f, 70f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(52f, 84f), end = Offset(72f, 84f), strokeWidth = 2.2f, cap = StrokeCap.Round)

            // Warm amber accent mark
            drawCircle(
                color = primaryColor,
                radius = 7f,
                center = Offset(96f, 42f)
            )
        }
    }
}
@Composable
fun YaadStateMessage(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    illustration: @Composable (() -> Unit)? = null
) {
    val isError = title.isNotBlank()
    val iconSize = if (isError) 64.dp else Dimens.emptyIllustrationSize

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.pageMargin),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (illustration != null) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    illustration()
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(iconSize),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (title.isNotBlank()) {
                Spacer(modifier = Modifier.height(Dimens.lg))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            if (body.isNotBlank()) {
                Spacer(modifier = Modifier.height(Dimens.xl))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = Dimens.emptyTextMaxWidth)
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(Dimens.xl))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = Dimens.minTouchTarget)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
