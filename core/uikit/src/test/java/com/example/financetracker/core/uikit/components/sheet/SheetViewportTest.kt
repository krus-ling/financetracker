package com.example.financetracker.core.uikit.components.sheet

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetViewportTest {
    @Test
    fun focusExpandsFormBeforeKeyboardMoves() {
        val height = sheetViewportHeight(available = 800, headroom = 300, lift = 40, minimum = 100)
        assertEquals(540, height)
    }

    @Test
    fun keyboardJumpDoesNotMoveTopWhileLiftIsUnchanged() {
        val gaps = listOf(800, 600, 450).map { available ->
            available - sheetViewportHeight(available, headroom = 300, lift = 80, minimum = 100)
        }
        assertEquals(listOf(220, 220, 220), gaps)
    }

    @Test
    fun shortKeyboardPreservesNaturalHeight() {
        val height = sheetViewportHeight(available = 650, headroom = 300, lift = 150, minimum = 100)
        assertEquals(500, height)
    }

    @Test
    fun tallKeyboardLeavesSpaceForFocusedFieldWithinAvailableBounds() {
        assertEquals(100, sheetViewportHeight(available = 320, headroom = 300, lift = 0, minimum = 100))
        assertEquals(72, sheetViewportHeight(available = 72, headroom = 300, lift = 0, minimum = 100))
        assertEquals(0, sheetViewportHeight(available = 0, headroom = 300, lift = 0, minimum = 100))
    }
}
