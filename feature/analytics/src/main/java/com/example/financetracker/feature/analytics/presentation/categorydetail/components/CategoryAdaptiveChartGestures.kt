package com.example.financetracker.feature.analytics.presentation.categorydetail.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.financetracker.feature.analytics.domain.CategoryChartScale
import com.example.financetracker.feature.analytics.domain.ChartWindowBounds
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Смещение в долях столбца относительно окна, с которого начался жест. */
internal data class ChartDragFrame(
    val scale: CategoryChartScale,
    val startEndKey: Long,
    val offsetSlots: Float,
    val targetEndKey: Long = startEndKey,
    val finished: Boolean = false,
)

@Stable
internal class ChartDragMotion {
    var frame by mutableStateOf<ChartDragFrame?>(null)

    /** Компенсирует сдвиг ключей при обновлении окна, чтобы столбцы продолжали движение плавно. */
    fun slotsFor(window: ChartWindowBounds): Float {
        val active = frame ?: return 0f
        if (window.scale != active.scale ||
            (window.windowEndKey != active.startEndKey && window.windowEndKey != active.targetEndKey)
        ) return 0f

        return active.offsetSlots + (window.windowEndKey - active.startEndKey)
    }

    /** Убирает завершённое смещение, когда получено новое окно или изменился масштаб. */
    fun clearIfArrived(window: ChartWindowBounds) {
        val active = frame ?: return
        if (window.scale != active.scale ||
            (window.windowEndKey != active.startEndKey && window.windowEndKey != active.targetEndKey) ||
            (active.finished && window.windowEndKey == active.targetEndKey)
        ) {
            frame = null
        }
    }

    /** Проверяет, ожидается ли окно, запрошенное предыдущим свайпом. */
    fun isWaitingForWindow(window: ChartWindowBounds): Boolean {
        val active = frame ?: return false
        return active.scale == window.scale && window.windowEndKey == active.startEndKey &&
            active.targetEndKey != active.startEndKey
    }
}

/** Сохраняет движение между обновлениями окна и сбрасывает смещение при смене масштаба. */
@Composable
internal fun rememberChartDragMotion(window: ChartWindowBounds): ChartDragMotion {
    val motion = remember { ChartDragMotion() }
    SideEffect { motion.clearIfArrived(window) }
    return motion
}

/**
 * Обрабатывает горизонтальную прокрутку и дискретный щипок.
 * Вертикальное движение отдаётся родительскому списку, касание обрабатывает сам столбец.
 */
@Composable
internal fun Modifier.chartGestures(
    window: ChartWindowBounds,
    motion: ChartDragMotion,
    onPan: (Int) -> Unit,
    onZoom: (CategoryChartScale, Float) -> Unit,
): Modifier {
    val latestWindow by rememberUpdatedState(window)
    val latestPan by rememberUpdatedState(onPan)
    val latestZoom by rememberUpdatedState(onZoom)
    val haptic by rememberUpdatedState(LocalHapticFeedback.current)
    val scope = rememberCoroutineScope()

    return pointerInput(Unit) {
        var settle: Job? = null
        try {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var origin: ChartWindowBounds? = null
                var offsetSlots = 0f
                var pinchStartDistance: Float? = null
                var pinchAnchor = 0.5f
                var pinchTriggered = false

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break

                    if (pressed.size >= 2) {
                        if (pinchStartDistance == null) {
                            settle?.cancel()
                            motion.frame = null
                            origin = null
                            val first = pressed[0].position
                            val second = pressed[1].position
                            pinchStartDistance = (first - second).getDistance().coerceAtLeast(1f)
                            pinchAnchor = ((first.x + second.x) / 2f / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        } else if (!pinchTriggered) {
                            val distance = (pressed[0].position - pressed[1].position).getDistance()
                            val ratio = distance / pinchStartDistance
                            val current = latestWindow.scale
                            val target = when {
                                ratio > 1.18f -> CategoryChartScale.entries.getOrNull(current.ordinal - 1)
                                ratio < 0.84f -> CategoryChartScale.entries.getOrNull(current.ordinal + 1)
                                else -> null
                            }
                            if (target != null) {
                                pinchTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestZoom(target, pinchAnchor)
                            }
                        }
                        event.changes.forEach { it.consume() }
                        continue
                    }
                    if (pinchStartDistance != null) {
                        event.changes.forEach { it.consume() }
                        continue
                    }

                    val change = pressed.first()
                    val current = latestWindow
                    if (change.isConsumed || change.id != down.id ||
                        (origin != null &&
                            (origin.scale != current.scale || origin.windowEndKey != current.windowEndKey))
                    ) {
                        if (origin != null) motion.frame = null
                        origin = null
                        break
                    }

                    if (origin == null) {
                        val dx = abs(change.position.x - down.position.x)
                        val dy = abs(change.position.y - down.position.y)
                        val slop = viewConfiguration.touchSlop
                        if (dy > slop && dy >= dx) break
                        if (dx <= slop || dx <= dy) continue
                        if (motion.isWaitingForWindow(current)) {
                            // Поглощаем горизонтальный свайп во время подгрузки окна, чтобы не уйти в HorizontalPager
                            change.consume()
                            continue
                        }
                        settle?.cancel()
                        offsetSlots = motion.slotsFor(current)
                        origin = current
                    }

                    change.consume()
                    val count = origin.scale.visibleCount
                    val slotWidth = (size.width.toFloat() / count).coerceAtLeast(1f)
                    val maxRight = minOf(count.toLong(), origin.windowEndKey - origin.oldestEndKey).toFloat()
                    val maxLeft = minOf(count.toLong(), origin.newestEndKey - origin.windowEndKey).toFloat()
                    val dx = change.position.x - change.previousPosition.x
                    offsetSlots = (offsetSlots + dx / slotWidth).coerceIn(-maxLeft, maxRight)
                    motion.frame = ChartDragFrame(origin.scale, origin.windowEndKey, offsetSlots)
                }

                origin?.let { start ->
                    val steps = -offsetSlots.roundToInt()
                    val released = ChartDragFrame(
                        scale = start.scale,
                        startEndKey = start.windowEndKey,
                        offsetSlots = offsetSlots,
                        targetEndKey = start.windowEndKey + steps,
                    )
                    motion.frame = released
                    if (steps != 0) latestPan(steps)
                    settle = scope.launch {
                        Animatable(released.offsetSlots).animateTo(-steps.toFloat(), tween(140)) {
                            if (motion.frame?.startEndKey == released.startEndKey &&
                                motion.frame?.scale == released.scale
                            ) {
                                motion.frame = released.copy(offsetSlots = value)
                            }
                        }
                        if (motion.frame?.startEndKey == released.startEndKey &&
                            motion.frame?.scale == released.scale
                        ) {
                            motion.frame = released.copy(offsetSlots = -steps.toFloat(), finished = true)
                            motion.clearIfArrived(latestWindow)
                        }
                    }
                }
            }
        } finally {
            settle?.cancel()
            motion.frame = null
        }
    }
}
