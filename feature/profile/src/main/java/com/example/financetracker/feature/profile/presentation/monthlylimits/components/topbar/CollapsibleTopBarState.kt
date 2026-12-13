package com.example.financetracker.feature.profile.presentation.monthlylimits.components.topbar

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver

/**
 * Управляет состоянием раскрывающейся верхней панели.
 *
 * Хранит степень раскрытия крупного заголовка и ограничивает
 * смещение панели при обработке вертикальной прокрутки.
 *
 * Степень раскрытия представлена значением от 0 до 1,
 * что позволяет независимо от размеров экрана рассчитывать
 * высоту, положение и прозрачность элементов панели.
 *
 * @param initiallyExpanded Определяет начальное состояние крупного заголовка.
 */
internal class CollapsibleTopBarState(
    initiallyExpanded: Boolean = false,
) {
    /** Степень раскрытия заголовка от 0 (компактный) до 1 (полностью раскрытый). */
    var expansionFraction by mutableFloatStateOf(
        if (initiallyExpanded) 1f else 0f
    )
        private set

    /**
     * Изменяет степень раскрытия панели в пределах доступной высоты.
     *
     * Положительное смещение раскрывает заголовок, отрицательное — сворачивает.
     *
     * @param deltaPx Вертикальное смещение в пикселях.
     * @param maxExpansionPx Максимальная высота раскрываемой области в пикселях.
     * @return Смещение в пикселях, фактически потреблённое панелью.
     */
    fun consumeScrollDelta(
        deltaPx: Float,
        maxExpansionPx: Float,
    ): Float {
        if (maxExpansionPx <= 0f) return 0f

        val previousOffset = expansionFraction * maxExpansionPx

        val newOffset = (previousOffset + deltaPx)
            .coerceIn(0f, maxExpansionPx)

        expansionFraction = newOffset / maxExpansionPx

        return newOffset - previousOffset
    }

    /**
     * Плавно доводит частично раскрытую панель до конечного положения.
     *
     * Скорость начала инерционной прокрутки определяет целевое положение
     * панели, а остаточная скорость используется для плавного продолжения
     * движения после завершения прокрутки списка.
     *
     * @param flingVelocity Вертикальная скорость начала инерционной прокрутки
     * в пикселях в секунду.
     * @param remainingVelocity Остаточная вертикальная скорость в пикселях в секунду.
     * @param maxExpansionPx Максимальная высота раскрываемой области в пикселях.
     * @param preferCompact При слабом жесте сворачивания доводит панель
     * до компактного положения независимо от степени раскрытия.
     */
    suspend fun settle(
        flingVelocity: Float,
        remainingVelocity: Float,
        maxExpansionPx: Float,
        preferCompact: Boolean,
    ) {
        if (maxExpansionPx <= 0f) return
        if (expansionFraction == 0f || expansionFraction == 1f) return

        val flingVelocityFraction = flingVelocity / maxExpansionPx
        val remainingVelocityFraction = remainingVelocity / maxExpansionPx

        val targetFraction = if (preferCompact) {
            0f
        } else {
            resolveTargetFraction(flingVelocityFraction)
        }

        animate(
            initialValue = expansionFraction,
            targetValue = targetFraction,
            initialVelocity = remainingVelocityFraction,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ) { value, _ ->
            expansionFraction = value.coerceIn(0f, 1f)
        }
    }

    /**
     * Определяет конечное положение панели после завершения жеста.
     *
     * При достаточной скорости приоритет имеет направление движения.
     * При медленном жесте используется текущая степень раскрытия.
     *
     * @param velocityFraction Скорость изменения степени раскрытия за секунду.
     * @return 0f для компактного положения или 1f для раскрытого.
     */
    private fun resolveTargetFraction(velocityFraction: Float): Float {
        return when {
            velocityFraction >= VELOCITY_THRESHOLD -> 1f
            velocityFraction <= -VELOCITY_THRESHOLD -> 0f
            expansionFraction >= EXPANSION_THRESHOLD -> 1f
            else -> 0f
        }
    }

    companion object {

        /** Порог восстановления раскрытого положения панели. */
        private const val EXPANSION_THRESHOLD = 0.5f

        /** Порог выбора положения самой панели в долях её высоты за секунду. */
        private const val VELOCITY_THRESHOLD = 1.5f

        /** Сохраняет ближайшее устойчивое положение панели при пересоздании экрана. */
        val Saver = Saver<CollapsibleTopBarState, Boolean>(
            save = { state ->
                state.expansionFraction >= EXPANSION_THRESHOLD
            },
            restore = { expanded ->
                CollapsibleTopBarState(initiallyExpanded = expanded)
            },
        )
    }
}

/**
 * Создаёт и запоминает состояние раскрывающейся верхней панели.
 *
 * Восстанавливает положение панели после пересоздания экрана.
 *
 * @param initiallyExpanded Определяет начальное состояние при первом открытии.
 */
@Composable
internal fun rememberCollapsibleTopBarState(
    initiallyExpanded: Boolean = false,
): CollapsibleTopBarState {
    return rememberSaveable(saver = CollapsibleTopBarState.Saver) {
        CollapsibleTopBarState(initiallyExpanded = initiallyExpanded)
    }
}