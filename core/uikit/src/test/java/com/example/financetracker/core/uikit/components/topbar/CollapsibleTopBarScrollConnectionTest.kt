package com.example.financetracker.core.uikit.components.topbar

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

/** Проверяет передачу движения между заголовком и списком при разных жестах. */
@OptIn(ExperimentalCoroutinesApi::class)
class CollapsibleTopBarScrollConnectionTest {

    private val state = CollapsibleTopBarState(initiallyExpanded = true)
    private var listSettles = 0

    private fun CoroutineScope.createConnection() = CollapsibleTopBarScrollConnection(
        state = state,
        maxExpansionPx = 500f,
        settleList = { listSettles++ },
        coroutineScope = this
    )

    private fun CollapsibleTopBarScrollConnection.drag(deltaY: Float) = onPreScroll(
        available = Offset(x = 0f, y = deltaY),
        source = NestedScrollSource.UserInput,
    ).y

    @Test
    fun shortSwipe_stopsAtCompactEvenWithHighReleaseVelocity() = runTest(FrameClock()) {
        val connection = createConnection()
        connection.drag(-200f)
        val velocity = Velocity(0f, -4_000f)
        assertEquals(velocity, connection.onPreFling(velocity))

        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        advanceUntilIdle()
        assertEquals(0f, state.expansionFraction, 0f)
        assertEquals(0f, connection.drag(-80f), 0f)
    }

    @Test
    fun moderateSwipe_nearCompact_doesNotFlingTheList() = runTest(FrameClock()) {
        val connection = createConnection()
        connection.drag(-420f)
        val velocity = Velocity(0f, -2_500f)
        assertEquals(velocity, connection.onPreFling(velocity))

        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        advanceUntilIdle()
        assertEquals(0f, state.expansionFraction, 0f)
    }

    @Test
    fun releaseWithoutVelocity_stillCollapsesAfterShortDrag() = runTest(FrameClock()) {
        val connection = createConnection()
        connection.drag(-60f)
        connection.onPreFling(Velocity.Zero)
        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        advanceUntilIdle()

        assertEquals(0f, state.expansionFraction, 0f)
    }

    @Test
    fun strongSwipe_passesVelocityAndOnlyConsumesRemainingHeaderHeight() = runTest(FrameClock()) {
        val connection = createConnection()
        connection.drag(-350f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -4_000f)))

        val consumed = connection.onPreScroll(
            available = Offset(0f, -240f),
            source = NestedScrollSource.SideEffect,
        )
        assertEquals(-150f, consumed.y, 0.001f)
        assertEquals(0f, state.expansionFraction, 0f)
        connection.onPostFling(Velocity(0f, -4_000f), Velocity.Zero)
        advanceUntilIdle()
        assertEquals(1, listSettles)
    }

    @Test
    fun continuousDrag_passesExcessDistanceAndNextGestureToList() = runTest(FrameClock()) {
        val connection = createConnection()
        assertEquals(-400f, connection.drag(-400f), 0.001f)
        assertEquals(-100f, connection.drag(-180f), 0.001f)
        assertEquals(0f, connection.drag(-60f), 0f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
        connection.onPostFling(Velocity(0f, -900f), Velocity.Zero)
        advanceUntilIdle()

        assertEquals(0f, connection.drag(-80f), 0f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -1_000f)))
    }

    @Test
    fun reverseDrag_allowsReopeningBeforeRelease() = runTest(FrameClock()) {
        val connection = createConnection()
        connection.drag(-200f)
        connection.drag(100f)
        connection.onPostScroll(Offset.Zero, Offset(0f, 100f), NestedScrollSource.UserInput)
        connection.onPreFling(Velocity.Zero)
        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        advanceUntilIdle()

        assertEquals(1f, state.expansionFraction, 0f)
    }

    /** Кадры пружины используют виртуальное время runTest. */
    private class FrameClock : MonotonicFrameClock {
        private var nanos = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(16.milliseconds)
            nanos += 16_000_000L
            return onFrame(nanos)
        }
    }
}