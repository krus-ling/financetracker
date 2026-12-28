package com.example.financetracker.core.uikit.components.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

// Отменённый до первого кадра запрос IME может оставить полю фокус без видимой клавиатуры.
private const val ImeRequestTimeoutMillis = 1_500L

/**
 * Плавно поднимает верх компактной формы при фокусе внутри неё.
 *
 * Применяется перед verticalScroll только к области полей. Высоту под клавиатуру
 * уже вычел ModalBottomSheet. Меняем оставшееся место над шторкой, чтобы кнопки
 * следовали за системной клавиатурой даже при пропуске кадров её анимации.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Modifier.animateSheetViewport(enabled: Boolean): Modifier {
    if (!enabled) return this

    val density = LocalDensity.current
    val inputMode = LocalInputModeManager.current
    val ime = WindowInsets.ime
    val target = WindowInsets.imeAnimationTarget
    val navigation = WindowInsets.navigationBars
    val lift = remember(density) { Animatable(0f) }
    var headroom by remember(density) { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(lift, ime, target, navigation, inputMode) {
        var hadFocus = false
        snapshotFlow {
            val keyboard = (target.getBottom(density) - navigation.getBottom(density)).coerceAtLeast(0)
            focused to minOf(headroom, keyboard)
        }.collectLatest { (hasFocus, destination) ->
            val gainedFocus = hasFocus && !hadFocus
            hadFocus = hasFocus
            // Пока клавиатура запускается, сохраняем предварительное раскрытие.
            // Новый размер IME или потеря фокуса прервут движение с текущей позиции.
            val anticipate = gainedFocus && destination == 0 &&
                ime.getBottom(density) == 0 && inputMode.inputMode == InputMode.Touch
            val end = if (anticipate) {
                minOf(headroom.toFloat(), with(density) { 40.dp.toPx() })
            } else {
                destination.toFloat()
            }
            val motion = tween<Float>(durationMillis = 280, easing = LinearOutSlowInEasing)
            if (lift.value != end) lift.animateTo(end, motion)
            if (anticipate && end > 0f) {
                // collectLatest отменяет ожидание сразу при появлении IME или потере фокуса.
                delay(ImeRequestTimeoutMillis.milliseconds)
                lift.animateTo(0f, motion)
            }
        }
    }

    return onFocusChanged { focused = it.hasFocus }
        .focusGroup()
        .layout { measurable, constraints ->
            val current = (ime.getBottom(this) - navigation.getBottom(this)).coerceAtLeast(0)
            val offset = lift.value.roundToInt()
            val atRest = current == 0 && offset == 0
            // В покое отдаём измерение самой форме, в том числе при открытой IME.
            val resizing = offset != minOf(current, headroom)
            val bounds = if (resizing && constraints.hasBoundedHeight) {
                val height = sheetViewportHeight(
                    available = constraints.maxHeight,
                    headroom = headroom,
                    lift = offset,
                    minimum = maxOf(constraints.minHeight, 112.dp.roundToPx()),
                )
                constraints.copy(minHeight = height, maxHeight = height)
            } else {
                constraints
            }
            val child = measurable.measure(bounds)
            if (atRest && constraints.hasBoundedHeight) {
                headroom = constraints.maxHeight - child.height
            }
            layout(child.width, child.height) { child.placeRelative(0, 0) }
        }
}

/** Оставляем видимым хотя бы поле с подсказкой, пока верх шторки догоняет клавиатуру. */
internal fun sheetViewportHeight(available: Int, headroom: Int, lift: Int, minimum: Int): Int {
    val gap = (headroom - lift).coerceAtLeast(0)
    return (available - gap).coerceIn(minOf(minimum, available), available)
}
