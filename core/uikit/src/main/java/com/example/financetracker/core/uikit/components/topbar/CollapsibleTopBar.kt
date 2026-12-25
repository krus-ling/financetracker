package com.example.financetracker.core.uikit.components.topbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme
import kotlin.math.roundToInt

/** Минимальная высота компактной верхней панели. */
val CompactTopBarHeight = 64.dp

/** Расстояние прокрутки до полного перехода компактной панели в плавающие кнопки. */
val CompactTopBarCollapseDistance = 18.dp

/**
 * Вычисляет степень сворачивания компактной шапки (0..1) по состоянию [listState].
 *
 * Возвращает [State], чтобы чтение значения происходило внутри лямбд Layout/Draw-фаз
 * без рекомпозиции экрана при прокрутке.
 */
@Composable
fun rememberTopBarCollapseFraction(
    listState: LazyListState,
    collapseDistance: Dp = CompactTopBarCollapseDistance,
): State<Float> {
    val collapseDistancePx = with(LocalDensity.current) { collapseDistance.toPx() }
    return remember(listState, collapseDistancePx) {
        derivedStateOf {
            if (collapseDistancePx <= 0f || listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
            }
        }
    }
}

/**
 * Верхняя панель с раскрывающимся заголовком.
 *
 * В компактном состоянии отображает заголовок рядом с кнопкой возврата и блоком правых действий.
 * При раскрытии крупный заголовок появляется над кнопкой возврата,
 * увеличивая высоту панели.
 *
 * Переведена на Layout/Draw фазы для достижения 0 рекомпозиций при прокрутке.
 *
 * @param title Заголовок экрана.
 * @param backContentDescription Описание кнопки возврата для средств доступности.
 * @param state Состояние раскрытия панели.
 * @param maxExpansionHeight Максимальная высота области крупного заголовка.
 * @param onBack Обработчик нажатия кнопки возврата.
 * @param modifier Модификатор корневого контейнера панели.
 * @param collapseFraction Лямбда степени перехода компактной панели в плавающую кнопку (0..1).
 * @param actions Необязательный слот кнопок действий в правой части компактной строки панели.
 */
@Composable
fun CollapsibleTopBar(
    title: String,
    backContentDescription: String,
    state: CollapsibleTopBarState,
    maxExpansionHeight: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    collapseFraction: () -> Float = { 0f },
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val maxExpansionPx = with(LocalDensity.current) { maxExpansionHeight.toPx() }
    val floatingBgColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clipToBounds()
                .layout { measurable, constraints ->
                    val heightPx = (maxExpansionPx * state.expansionFraction)
                        .roundToInt()
                        .coerceAtLeast(0)
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = heightPx, maxHeight = heightPx)
                    )
                    layout(constraints.maxWidth, heightPx) {
                        placeable.placeRelative(0, 0)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .offset { IntOffset(0, (CompactTopBarHeight / 4f).roundToPx()) }
                    .graphicsLayer { alpha = (state.expansionFraction * 2f - 1f).coerceIn(0f, 1f) },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        CompactTopBarRow(
            title = title,
            backContentDescription = backContentDescription,
            expansionFraction = { state.expansionFraction },
            onBack = onBack,
            collapseFraction = collapseFraction,
            floatingBgColor = floatingBgColor,
            actions = actions,
        )
    }
}

/**
 * Компактная верхняя панель без крупного раскрывающегося заголовка.
 *
 * Поддерживает плавный переход в плавающие круглые кнопки и слот правых действий [actions].
 *
 * @param title Заголовок экрана.
 * @param backContentDescription Описание кнопки возврата для средств доступности.
 * @param onBack Обработчик нажатия кнопки возврата.
 * @param modifier Модификатор корневого контейнера панели.
 * @param collapseFraction Лямбда степени перехода компактной панели в плавающие кнопки (0..1).
 * @param actions Необязательный слот кнопок действий в правой части панели.
 */
@Composable
fun CollapsibleTopBar(
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    collapseFraction: () -> Float = { 0f },
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val floatingBgColor = MaterialTheme.colorScheme.surfaceVariant
    CompactTopBarRow(
        title = title,
        backContentDescription = backContentDescription,
        expansionFraction = { 0f },
        onBack = onBack,
        collapseFraction = collapseFraction,
        floatingBgColor = floatingBgColor,
        modifier = modifier,
        actions = actions,
    )
}

@Composable
private fun CompactTopBarRow(
    title: String,
    backContentDescription: String,
    expansionFraction: () -> Float,
    onBack: () -> Unit,
    collapseFraction: () -> Float,
    floatingBgColor: Color,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CompactTopBarHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .drawBehind {
                    val c = collapseFraction().coerceIn(0f, 1f)
                    if (c > 0f) {
                        drawCircle(floatingBgColor.copy(alpha = 0.95f * c))
                    }
                },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = backContentDescription,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }

        Text(
            text = title,
            modifier = Modifier
                .padding(start = 4.dp, end = if (actions != null) 8.dp else 16.dp)
                .weight(1f)
                .graphicsLayer {
                    val e = expansionFraction()
                    val c = collapseFraction().coerceIn(0f, 1f)
                    alpha = (1f - e * 2f).coerceIn(0f, 1f) * (1f - c)
                },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (actions != null) {
            Row(
                modifier = Modifier.drawBehind {
                    val c = collapseFraction().coerceIn(0f, 1f)
                    if (c > 0f) {
                        drawRoundRect(
                            color = floatingBgColor.copy(alpha = 0.95f * c),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    }
                },
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Preview(
    name = "Compact — Светлая тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CollapsibleTopBarCompactPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Месячные лимиты",
                backContentDescription = "Назад",
                state = rememberCollapsibleTopBarState(),
                maxExpansionHeight = 172.dp,
                onBack = {},
            )
        }
    }
}

@Preview(
    name = "Expanded — Тёмная тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CollapsibleTopBarExpandedPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Месячные лимиты",
                backContentDescription = "Назад",
                state = rememberCollapsibleTopBarState(
                    initiallyExpanded = true,
                ),
                maxExpansionHeight = 172.dp,
                onBack = {},
            )
        }
    }
}

@Preview(
    name = "Floating — Тёмная тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CollapsibleTopBarFloatingPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Месячные лимиты",
                backContentDescription = "Назад",
                state = rememberCollapsibleTopBarState(),
                maxExpansionHeight = 172.dp,
                onBack = {},
                collapseFraction = { 1f },
            )
        }
    }
}

@Preview(
    name = "Compact с кнопкой действия — Светлая тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CompactTopBarWithActionLightPreview() {
    FinancetrackerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Кафе и рестораны",
                backContentDescription = "Назад",
                onBack = {},
                actions = {
                    IconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "Справка",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        }
    }
}

@Preview(
    name = "Compact с кнопкой действия — Тёмная тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CompactTopBarWithActionDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Кафе и рестораны",
                backContentDescription = "Назад",
                onBack = {},
                actions = {
                    IconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "Справка",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        }
    }
}

@Preview(
    name = "Compact с кнопкой действия Floating — Тёмная тема",
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun CompactTopBarWithActionFloatingDarkPreview() {
    FinancetrackerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CollapsibleTopBar(
                title = "Кафе и рестораны",
                backContentDescription = "Назад",
                onBack = {},
                collapseFraction = { 1f },
                actions = {
                    IconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = "Справка",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        }
    }
}