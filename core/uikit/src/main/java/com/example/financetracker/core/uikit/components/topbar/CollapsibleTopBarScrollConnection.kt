package com.example.financetracker.core.uikit.components.topbar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Координирует вертикальную прокрутку списка и раскрытие верхней панели.
 *
 * При движении вверх сначала сворачивает раскрытый заголовок.
 * При движении вниз раскрывает заголовок после достижения начала списка.
 *
 * После завершения инерционной прокрутки плавно доводит частично
 * раскрытую панель до конечного положения. Новый пользовательский
 * жест прерывает выполняющуюся анимацию.
 *
 * @param state Состояние раскрывающейся верхней панели.
 * @param maxExpansionPx Максимальная высота раскрываемой области в пикселях.
 * @param settleList Доводит список до устойчивого положения
 * после завершения прокрутки при свёрнутой панели.
 * @param coroutineScope Область видимости корутин для запуска анимации доведения панели.
 */
class CollapsibleTopBarScrollConnection(
    private val state: CollapsibleTopBarState,
    private val maxExpansionPx: Float,
    private val settleList: suspend () -> Unit,
    private val coroutineScope: CoroutineScope
) : NestedScrollConnection {

    /** Текущая анимация доведения заголовка до конечного положения. */
    private var settleJob: Job? = null

    /** Признак сворачивания панели из полностью раскрытого положения. */
    private var collapsingFromExpanded = false

    /** Перехваченная скорость, включая нулевую. null означает передачу инерции списку. */
    private var collapseVelocityY: Float? = null

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (source == NestedScrollSource.UserInput) {
            settleJob?.cancel()
            settleJob = null

            if (available.y < 0f && state.expansionFraction == 1f) {
                collapsingFromExpanded = true
            }

            if (available.y > 0f) {
                collapsingFromExpanded = false
            }
        }

        if (available.y >= 0f || state.expansionFraction == 0f) {
            return Offset.Zero
        }

        val consumed = state.consumeScrollDelta(
            deltaPx = available.y,
            maxExpansionPx = maxExpansionPx,
        )

        return Offset(x = 0f, y = consumed)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (
            available.y <= 0f ||
            source != NestedScrollSource.UserInput ||
            state.expansionFraction == 1f
        ) {
            return Offset.Zero
        }

        val consumedByHeader = state.consumeScrollDelta(
            deltaPx = available.y,
            maxExpansionPx = maxExpansionPx,
        )

        return Offset(x = 0f, y = consumedByHeader)
    }

    /**
     * Короткое движение доводит панель до компактного положения. Чтобы одним
     * броском прокрутить и список, нужно пройти заметную часть высоты панели
     * и сохранить скорость к моменту отпускания. Если палец уже прошёл
     * компактное положение, список продолжает движение без ограничений.
     */
    override suspend fun onPreFling(available: Velocity): Velocity {
        val flingIntoList = state.expansionFraction <= LIST_FLING_MAX_REMAINING_FRACTION &&
                available.y <= -maxExpansionPx * LIST_FLING_VELOCITY_THRESHOLD

        val snapToCompact = collapsingFromExpanded &&
                state.expansionFraction > 0f && available.y <= 0f && !flingIntoList

        collapsingFromExpanded = false
        collapseVelocityY = available.y.takeIf { snapToCompact }

        return if (snapToCompact) Velocity(x = 0f, y = available.y) else Velocity.Zero
    }

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity {
        val capturedVelocity = collapseVelocityY
        collapseVelocityY = null

        if (state.expansionFraction == 0f) {
            settleList()
            return Velocity.Zero
        }

        if (state.expansionFraction == 1f) {
            return Velocity.Zero
        }

        settleJob?.cancel()
        settleJob = coroutineScope.launch {
            state.settle(
                flingVelocity = capturedVelocity ?: (consumed.y + available.y),
                remainingVelocity = capturedVelocity ?: available.y,
                maxExpansionPx = maxExpansionPx,
                preferCompact = capturedVelocity != null,
            )
        }

        return Velocity(x = 0f, y = available.y)
    }

    private companion object {
        /** Бросок передаётся списку, когда пройдена хотя бы половина пути сворачивания. */
        const val LIST_FLING_MAX_REMAINING_FRACTION = 0.5f

        /** Минимальная скорость броска в список в высотах раскрываемой области за секунду. */
        const val LIST_FLING_VELOCITY_THRESHOLD = 6.5f
    }
}
