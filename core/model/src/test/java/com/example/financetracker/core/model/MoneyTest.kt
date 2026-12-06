package com.example.financetracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun `exact addition of kopecks produces exact minor units`() {
        val tenKopecks = Money(10L)
        val twentyKopecks = Money(20L)
        val sum = tenKopecks + twentyKopecks

        assertEquals(Money(30L), sum)
    }

    @Test
    fun `parse 19 point 99 parses to exact 1999 minor units`() {
        val money = Money.parseOrNull("19.99")
        assertEquals(Money(1_999L), money)
    }

    @Test
    fun `parseOrNull parses valid string representations correctly`() {
        assertEquals(Money(150_050L), Money.parseOrNull("1 500,50"))
        assertEquals(Money(150_050L), Money.parseOrNull("1500.5"))
        assertEquals(Money(150_000L), Money.parseOrNull("1500"))
        assertEquals(Money(-50L), Money.parseOrNull("-0,50"))
        assertEquals(Money(-4_200L), Money.parseOrNull("−42"))
        assertEquals(Money(50L), Money.parseOrNull(".50"))
    }

    @Test
    fun `parseOrNull returns null for invalid or overflowing strings`() {
        assertNull(Money.parseOrNull(""))
        assertNull(Money.parseOrNull("   "))
        assertNull(Money.parseOrNull("abc"))
        assertNull(Money.parseOrNull("12.345"))
        assertNull(Money.parseOrNull("1.2.3"))
        assertNull(Money.parseOrNull("99999999999999999999"))
    }

    @Test
    fun `abs returns positive money amount`() {
        val negativeMoney = Money(-1_500_00L)
        val positiveMoney = Money(1_500_00L)

        assertEquals(Money(1_500_00L), negativeMoney.abs())
        assertEquals(Money(1_500_00L), positiveMoney.abs())
    }

    @Test
    fun `sumOfMoney sums collection of items using selector`() {
        data class Item(val price: Money)

        val items = listOf(
            Item(Money(100L)),
            Item(Money(250L)),
            Item(Money(350L))
        )

        val total = items.sumOfMoney { it.price }
        assertEquals(Money(700L), total)
    }

    @Test
    fun `properties isZero isPositive and isNegative work correctly`() {
        assertTrue(Money.ZERO.isZero)
        assertFalse(Money.ZERO.isPositive)
        assertFalse(Money.ZERO.isNegative)

        val positive = Money(100L)
        assertTrue(positive.isPositive)
        assertFalse(positive.isZero)
        assertFalse(positive.isNegative)

        val negative = Money(-100L)
        assertTrue(negative.isNegative)
        assertFalse(negative.isZero)
        assertFalse(negative.isPositive)
    }

    @Test
    fun `majorPart and minorPart decompose money correctly`() {
        val money = Money(150_050L)
        assertEquals(1500L, money.majorPart)
        assertEquals(50, money.minorPart)

        val negativeMoney = Money(-150_050L)
        assertEquals(-1500L, negativeMoney.majorPart)
        assertEquals(50, negativeMoney.minorPart)
    }
}
