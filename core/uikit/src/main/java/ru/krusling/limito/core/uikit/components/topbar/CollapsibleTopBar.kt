package ru.krusling.limito.core.uikit.components.topbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.krusling.limito.core.uikit.components.icon.AppIcons
import ru.krusling.limito.core.uikit.components.scroll.TopBarEdgeFadeExtraHeight
import ru.krusling.limito.core.uikit.components.scroll.TopEdgeFade
import ru.krusling.limito.core.uikit.theme.FinancetrackerTheme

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
 * Компактная верхняя панель с заголовком, кнопкой возврата и опциональным слотом действий.
 *
 * Поддерживает плавный переход в плавающие круглые кнопки при скролле.
 *
 * @param title Заголовок экрана.
 * @param backContentDescription Описание кнопки возврата для средств доступности.
 * @param onBack Обработчик нажатия кнопки возврата.
 * @param modifier Модификатор корневого контейнера панели.
 * @param collapseFraction Лямбда степени перехода компактной панели в плавающие кнопки (0..1).
 * @param titleMaxLines Максимальное число строк заголовка.
 * @param actions Необязательный слот кнопок действий в правой части панели.
 */
@Composable
fun CollapsibleTopBar(
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    collapseFraction: () -> Float = { 0f },
    titleMaxLines: Int = 1,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val floatingBgColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier.fillMaxWidth()) {

        TopEdgeFade(
            alpha = collapseFraction,
            height = CompactTopBarHeight + TopBarEdgeFadeExtraHeight
        )

        Row(
            modifier = Modifier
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
                    painter = painterResource(AppIcons.ChevronLeft),
                    contentDescription = backContentDescription,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            Text(
                text = title,
                modifier = Modifier
                    .padding(
                        start = 4.dp,
                        end = if (actions != null) 8.dp else 16.dp,
                        top = if (titleMaxLines > 1) 6.dp else 0.dp,
                        bottom = if (titleMaxLines > 1) 6.dp else 0.dp,
                    )
                    .weight(1f)
                    .graphicsLayer {
                        val c = collapseFraction().coerceIn(0f, 1f)
                        alpha = 1f - c
                    },
                style = MaterialTheme.typography.titleLarge,
                lineHeight = if (titleMaxLines > 1) 24.sp else TextUnit.Unspecified,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = titleMaxLines,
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
                            painter = painterResource(AppIcons.Help),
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
                            painter = painterResource(AppIcons.Help),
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
                            painter = painterResource(AppIcons.Help),
                            contentDescription = "Справка",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )
        }
    }
}