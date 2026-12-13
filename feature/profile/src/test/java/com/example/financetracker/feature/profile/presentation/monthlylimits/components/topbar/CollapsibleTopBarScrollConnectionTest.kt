package com.example.financetracker.feature.profile.presentation.monthlylimits.components.topbar

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Проверяет передачу движения между заголовком и списком при разных жестах. */
class CollapsibleTopBarScrollConnectionTest {

    private val state = CollapsibleTopBarState(initiallyExpanded = true)
    private var listSettles = 0
    private val connection = CollapsibleTopBarScrollConnection(
        state = state,
        maxExpansionPx = 500f,
        settleList = { listSettles++ },
    )

    private fun drag(deltaY: Float) = connection.onPreScroll(
        available = Offset(x = 0f, y = deltaY),
        source = NestedScrollSource.UserInput,
    ).y

    @Test
    fun shortSwipe_stopsAtCompactEvenWithHighReleaseVelocity() = runTest(FrameClock()) {
        drag(-200f)
        val velocity = Velocity(0f, -4_000f)
        assertEquals(velocity, connection.onPreFling(velocity))

        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        assertEquals(0f, state.expansionFraction, 0f)
        assertEquals(0f, drag(-80f), 0f)
    }

    @Test
    fun moderateSwipe_nearCompact_doesNotFlingTheList() = runTest(FrameClock()) {
        drag(-420f)
        val velocity = Velocity(0f, -2_500f)
        assertEquals(velocity, connection.onPreFling(velocity))

        connection.onPostFling(Velocity.Zero, Velocity.Zero)
        assertEquals(0f, state.expansionFraction, 0f)
    }

    @Test
    fun releaseWithoutVelocity_stillCollapsesAfterShortDrag() = runTest(FrameClock()) {
        drag(-60f)
        connection.onPreFling(Velocity.Zero)
        connection.onPostFling(Velocity.Zero, Velocity.Zero)

        assertEquals(0f, state.expansionFraction, 0f)
    }

    @Test
    fun strongSwipe_passesVelocityAndOnlyConsumesRemainingHeaderHeight() = runTest {
        drag(-350f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -4_000f)))

        val consumed = connection.onPreScroll(
            available = Offset(0f, -240f),
            source = NestedScrollSource.SideEffect,
        )
        assertEquals(-150f, consumed.y, 0.001f)
        assertEquals(0f, state.expansionFraction, 0f)
        connection.onPostFling(Velocity(0f, -4_000f), Velocity.Zero)
        assertEquals(1, listSettles)
    }

    @Test
    fun continuousDrag_passesExcessDistanceAndNextGestureToList() = runTest {
        assertEquals(-400f, drag(-400f), 0.001f)
        assertEquals(-100f, drag(-180f), 0.001f)
        assertEquals(0f, drag(-60f), 0f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -900f)))
        connection.onPostFling(Velocity(0f, -900f), Velocity.Zero)

        assertEquals(0f, drag(-80f), 0f)
        assertEquals(Velocity.Zero, connection.onPreFling(Velocity(0f, -1_000f)))
    }

    @Test
    fun reverseDrag_allowsReopeningBeforeRelease() = runTest(FrameClock()) {
        drag(-200f)
        drag(100f)
        connection.onPostScroll(Offset.Zero, Offset(0f, 100f), NestedScrollSource.UserInput)
        connection.onPreFling(Velocity.Zero)
        connection.onPostFling(Velocity.Zero, Velocity.Zero)

        assertEquals(1f, state.expansionFraction, 0f)
    }

    /** Кадры пружины используют виртуальное время runTest. */
    private class FrameClock : MonotonicFrameClock {
        private var nanos = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(16)
            nanos += 16_000_000L
            return onFrame(nanos)
        }
    }
}
