package com.example.financetracker.core.uikit.components.scroll

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetracker.core.uikit.theme.FinancetrackerTheme

/** Стандартная высота нижнего градиента растворения на дочерних экранах (без учёта системной панели). */
val StandardBottomEdgeFadeHeight = 96.dp

/** Дополнительная высота верхнего градиента ниже компактной шапки для плавного растворения контента. */
val TopBarEdgeFadeExtraHeight = 52.dp

/**
 * Рисует у верхнего края списка градиент высотой [height] от цвета фона к прозрачному.
 * В [alpha] читайте значение состояния, которое возвращает [rememberTopEdgeFadeAlpha].
 * Разместите компонент поверх списка у верхнего края контейнера.
 */
@Composable
fun TopEdgeFade(
    alpha: () -> Float,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    ScrollEdgeFade(alpha, height, modifier, isTop = true)
}

/**
 * Рисует у нижнего края списка зеркальный градиент высотой [height] до цвета фона.
 * В [alpha] читайте значение состояния, которое возвращает [rememberBottomEdgeFadeAlpha].
 * Разместите компонент поверх списка у нижнего края контейнера.
 */
@Composable
fun BottomEdgeFade(
    alpha: () -> Float,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    ScrollEdgeFade(alpha, height, modifier, isTop = false)
}

@Composable
private fun ScrollEdgeFade(
    fadeAlpha: () -> Float,
    height: Dp,
    modifier: Modifier,
    isTop: Boolean,
) {
    val background = MaterialTheme.colorScheme.background
    val gradient = remember(background, isTop) {
        val stops = if (isTop) {
            arrayOf(
                0.00f to background,
                0.32f to background.copy(alpha = 0.99f),
                0.52f to background.copy(alpha = 0.86f),
                0.72f to background.copy(alpha = 0.50f),
                0.88f to background.copy(alpha = 0.16f),
                1.00f to background.copy(alpha = 0f),
            )
        } else {
            arrayOf(
                0.00f to background.copy(alpha = 0f),
                0.12f to background.copy(alpha = 0.16f),
                0.28f to background.copy(alpha = 0.50f),
                0.48f to background.copy(alpha = 0.86f),
                0.68f to background.copy(alpha = 0.99f),
                1.00f to background,
            )
        }
        Brush.verticalGradient(colorStops = stops)
    }

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val a = fadeAlpha().coerceIn(0f, 1f)
                if (a > 0f) drawRect(brush = gradient, alpha = a)
            }
    )
}

/**
 * Непрозрачность верхнего градиента для [listState] обычного LazyColumn.
 * В начале списка равна нулю, за первые [fadeDistance] прокрутки возрастает до единицы.
 */
@Composable
fun rememberTopEdgeFadeAlpha(
    listState: LazyListState,
    fadeDistance: Dp = 32.dp,
): State<Float> {
    val distancePx = with(LocalDensity.current) { fadeDistance.toPx() }
    return remember(listState, distancePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) return@derivedStateOf 1f

            val offset = listState.firstVisibleItemScrollOffset
            when {
                offset == 0 -> 0f
                distancePx <= 0f -> 1f
                else -> (offset / distancePx).coerceIn(0f, 1f)
            }
        }
    }
}

/**
 * Непрозрачность нижнего градиента для [listState] обычного LazyColumn.
 * Плавно уменьшается от единицы до нуля на последних [fadeDistance] прокрутки
 * с учётом нижнего отступа контента. Для списка без прокрутки возвращает ноль.
 */
@Composable
fun rememberBottomEdgeFadeAlpha(
    listState: LazyListState,
    fadeDistance: Dp = 32.dp,
): State<Float> {
    val distancePx = with(LocalDensity.current) { fadeDistance.toPx() }
    return remember(listState, distancePx) {
        derivedStateOf {
            if (!listState.canScrollForward) return@derivedStateOf 0f
            if (distancePx <= 0f) return@derivedStateOf 1f

            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()
            if (last == null || last.index != layout.totalItemsCount - 1) return@derivedStateOf 1f

            val contentEnd = layout.viewportEndOffset - layout.afterContentPadding
            val remainingPx = last.offset + last.size - contentEnd
            (remainingPx / distancePx).coerceIn(0f, 1f)
        }
    }
}

@Preview(name = "Light", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 320)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 320)
@Preview(name = "Large font", fontScale = 1.5f, widthDp = 320)
@Composable
private fun ScrollEdgeFadePreview() {
    FinancetrackerTheme {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = 2)
        val top = rememberTopEdgeFadeAlpha(listState)
        val bottom = rememberBottomEdgeFadeAlpha(listState)
        Box(Modifier.height(240.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
            LazyColumn(state = listState) {
                items(count = 12, key = { it }) { index ->
                    Text(
                        text = "Счёт ${index + 1}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                }
            }
            TopEdgeFade({ top.value }, 88.dp, Modifier.align(Alignment.TopCenter))
            BottomEdgeFade({ bottom.value }, 88.dp, Modifier.align(Alignment.BottomCenter))
        }
    }
}
