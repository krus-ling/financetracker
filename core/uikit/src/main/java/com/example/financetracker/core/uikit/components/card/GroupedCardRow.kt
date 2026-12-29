package com.example.financetracker.core.uikit.components.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Позиция строки внутри визуально сгруппированной карточки (используется для виртуализации в `LazyColumn`). */
enum class GroupedCardRowPosition {
    SINGLE,
    FIRST,
    MIDDLE,
    LAST,
}

/** Вычисляет позицию строки по её индексу и последнему индексу группы. */
fun groupedCardRowPosition(index: Int, lastIndex: Int): GroupedCardRowPosition = when {
    lastIndex <= 0 -> GroupedCardRowPosition.SINGLE
    index == 0 -> GroupedCardRowPosition.FIRST
    index == lastIndex -> GroupedCardRowPosition.LAST
    else -> GroupedCardRowPosition.MIDDLE
}

/**
 * Обёртка для одной строки сгруппированной карточки внутри `LazyColumn`.
 *
 * Позволяет виртуализировать строки через `itemsIndexed` вместо монолитного `Column`,
 * полностью сохраняя внешний вид цельной карточки с единственной обводкой по внешнему периметру.
 */
@Composable
fun GroupedCardRow(
    position: GroupedCardRowPosition,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 1.dp,
    showDivider: Boolean = true,
    dividerHorizontalPadding: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = when (position) {
        GroupedCardRowPosition.SINGLE -> RoundedCornerShape(cornerRadius)
        GroupedCardRowPosition.FIRST -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
        GroupedCardRowPosition.MIDDLE -> RectangleShape
        GroupedCardRowPosition.LAST -> RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)
    }
    val borderColor = colors.outline.copy(alpha = 0.5f)
    val dividerColor = colors.outlineVariant.copy(alpha = 0.35f)
    val drawDivider = showDivider &&
        (position == GroupedCardRowPosition.FIRST || position == GroupedCardRowPosition.MIDDLE)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .drawWithContent {
                drawContent()
                val strokePx = borderWidth.toPx()
                val halfStroke = strokePx / 2f
                val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                val stroke = Stroke(width = strokePx)

                when (position) {
                    GroupedCardRowPosition.SINGLE -> {
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = stroke,
                        )
                    }

                    GroupedCardRowPosition.FIRST -> {
                        val path = Path().apply {
                            moveTo(halfStroke, size.height)
                            lineTo(halfStroke, radiusPx)
                            quadraticTo(halfStroke, halfStroke, radiusPx, halfStroke)
                            lineTo(size.width - radiusPx, halfStroke)
                            quadraticTo(size.width - halfStroke, halfStroke, size.width - halfStroke, radiusPx)
                            lineTo(size.width - halfStroke, size.height)
                        }
                        drawPath(path = path, color = borderColor, style = stroke)
                    }

                    GroupedCardRowPosition.MIDDLE -> {
                        drawLine(
                            color = borderColor,
                            start = Offset(halfStroke, 0f),
                            end = Offset(halfStroke, size.height),
                            strokeWidth = strokePx,
                        )
                        drawLine(
                            color = borderColor,
                            start = Offset(size.width - halfStroke, 0f),
                            end = Offset(size.width - halfStroke, size.height),
                            strokeWidth = strokePx,
                        )
                    }

                    GroupedCardRowPosition.LAST -> {
                        val path = Path().apply {
                            moveTo(halfStroke, 0f)
                            lineTo(halfStroke, size.height - radiusPx)
                            quadraticTo(halfStroke, size.height - halfStroke, radiusPx, size.height - halfStroke)
                            lineTo(size.width - radiusPx, size.height - halfStroke)
                            quadraticTo(
                                size.width - halfStroke,
                                size.height - halfStroke,
                                size.width - halfStroke,
                                size.height - radiusPx,
                            )
                            lineTo(size.width - halfStroke, 0f)
                        }
                        drawPath(path = path, color = borderColor, style = stroke)
                    }
                }
            },
    ) {
        content()
        if (drawDivider) {
            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = dividerHorizontalPadding),
            )
        }
    }
}
